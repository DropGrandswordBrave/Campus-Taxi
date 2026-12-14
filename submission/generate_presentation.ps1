# Windows PowerShell 5.1 + desktop PowerPoint. Run from any directory.
$ErrorActionPreference = 'Stop'
$source = Get-Content (Join-Path $PSScriptRoot 'presentation_slides.md') -Raw -Encoding UTF8
$blocks = @($source -split '(?m)^## ' | Select-Object -Skip 1)
if ($blocks.Count -ne 10) { throw 'Expected ten slide sections' }
$art = (Resolve-Path "$PSScriptRoot\..\app\src\main\res\drawable\taxi_mascot.png").Path
$base = Join-Path $PSScriptRoot 'Campus_Taxi_Presentation'
function Get-Ink([string]$hex) {
    [Convert]::ToInt32($hex.Substring(4,2)+$hex.Substring(2,2)+$hex.Substring(0,2),16)
}
$navy = Get-Ink '10283A'
$teal = Get-Ink '006D70'
$mint = Get-Ink '9DE6D9'
$gold = Get-Ink 'FFC650'
$paper = Get-Ink 'F5F6F0'
$white = Get-Ink 'FFFFFF'
$slate = Get-Ink '405968'
function Draw-Block($x,$y,$w,$h,$color,$shapeType=1) {
    $shape = $slide.Shapes.AddShape($shapeType,$x,$y,$w,$h)
    $shape.Line.Visible = 0
    $shape.Fill.Solid()
    $shape.Fill.ForeColor.RGB = $color
}
function Draw-Text($x,$y,$w,$h,$value,$size,$color,$bold=0) {
    $box = $slide.Shapes.AddTextbox(1,$x,$y,$w,$h)
    $f = $box.TextFrame
    $f.AutoSize = 0
    $f.WordWrap = -1
    $f.MarginLeft = 0
    $f.MarginRight = 0
    $f.MarginTop = 0
    $f.MarginBottom = 0
    $t = $f.TextRange
    $t.Text = $value
    $t.Font.Name = 'Calibri'
    $t.Font.Size = [single]$size
    $t.Font.Bold = [string]$bold
    $t.Font.Color.RGB = $color
    $t.ParagraphFormat.SpaceAfter = 0
    while ($t.BoundHeight -gt ($h+1) -or $t.BoundWidth -gt ($w+1)) {
        $size -= 0.5
        if ($size -lt 12) { throw "Text overflow on slide $n ($value)" }
        $t.Font.Size = [single]$size
    }
}
function Draw-Route($y,$ink,$stop) {
    Draw-Block 56 $y 846 3 $ink
    foreach ($x in 54,337,620,894) {
        Draw-Block $x ($y-6) 15 15 $ink 9
        Draw-Block ($x+4) ($y-2) 7 7 $stop 9
    }
}
$ppt = New-Object -ComObject PowerPoint.Application
$deck = $ppt.Presentations.Add(0)
try {
    $deck.PageSetup.SlideWidth = 960
    $deck.PageSetup.SlideHeight = 540
    $n = 0
    foreach ($block in $blocks) {
        $n++
        $lines = @($block -split '\r?\n' | Where-Object { $_.Trim() })
        $rows = @($lines | Where-Object { $_ -match '^- ' })
        $notes = ($lines | Where-Object { $_ -match '^> Speaker notes: ' }) -replace '^> Speaker notes: ',''
        if ($rows.Count -ne 3 -or !$notes) { throw "Missing content for slide $n" }
        $title = $lines[1].Substring(2)
        $slide = $deck.Slides.Add($n,12)
        $slide.NotesPage.Shapes.Placeholders.Item(2).TextFrame.TextRange.Text = $notes
        $dark = $n -in 1,5,10
        $bg = if ($dark) {$navy} else {$paper}
        $fg = if ($dark) {$white} else {$navy}
        $accent = if ($dark) {$mint} else {$teal}
        $slide.FollowMasterBackground = 0
        $slide.Background.Fill.Solid()
        $slide.Background.Fill.ForeColor.RGB = $bg
        Draw-Block 54 34 22 12 $gold
        Draw-Text 87 30 800 24 $lines[0].ToUpperInvariant() 15 $accent -1
        if ($n -eq 1) {
            Draw-Text 50 87 850 102 $title 82 $white -1
            Draw-Text 56 195 800 36 $lines[2] 23 $mint
            Draw-Route 257 $gold $navy
            $null = $slide.Shapes.AddPicture($art,0,-1,565,297,350,140)
            for ($i=0;$i -lt 3;$i++) {
                $parts = $rows[$i].Substring(2) -split ' \| '
                $y = 293+69*$i
                Draw-Text 56 $y 510 30 $parts[0] 20 $white -1
                Draw-Text 56 ($y+28) 510 26 $parts[1] 16 $mint
            }
        } else {
            Draw-Text 52 72 862 59 $title 39 $fg -1
            Draw-Text 55 139 853 60 $lines[2] 20 $accent
            if ($n -in 3,4,6,8) {
                for ($i=0;$i -lt 3;$i++) {
                    $parts = $rows[$i].Substring(2) -split ' \| '
                    $y = 205+91*$i
                    Draw-Block 54 $y 852 81 $white
                    Draw-Block 54 $y 6 81 $teal
                    Draw-Text 79 ($y+24) 260 33 $parts[0] 21 $teal -1
                    Draw-Text 351 ($y+10) 537 64 $parts[1] 18 $navy
                }
            } else {
                Draw-Route 220 $accent $bg
                for ($i=0;$i -lt 3;$i++) {
                    $parts = $rows[$i].Substring(2) -split ' \| '
                    $x = 54+283*$i
                    $label = if ($dark) {$gold} else {$teal}
                    $size = if ($n -in 5,9) {33} else {23}
                    Draw-Text $x 254 263 62 $parts[0] $size $label -1
                    Draw-Text $x 322 256 148 $parts[1] 18 $fg
                }
            }
            Draw-Block 54 489 852 1 $accent
            Draw-Text 54 500 700 21 'CAMPUS TAXI     /     SEONGWOO CHOI     /     15 DEC 2026' 12 $accent -1
            Draw-Text 852 500 66 21 ('{0:00} / 10' -f $n) 12 $accent -1
        }
    }
    $deck.RemoveDocumentInformation(8)
    $deck.SaveAs("$base.pptx",24)
    $deck.SaveAs("$base.pdf",32)
} finally {
    $deck.Saved = -1
    $deck.Close()
    [void][Runtime.InteropServices.Marshal]::ReleaseComObject($deck)
    [void][Runtime.InteropServices.Marshal]::ReleaseComObject($ppt)
}
