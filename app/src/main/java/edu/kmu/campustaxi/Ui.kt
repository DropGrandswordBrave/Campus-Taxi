package edu.kmu.campustaxi

import android.content.Context
import android.widget.Toast
import com.google.android.material.snackbar.Snackbar
import android.view.View

object Ui {
    fun toast(context: Context, message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    fun show(view: View, message: String) = Snackbar.make(view, message, Snackbar.LENGTH_LONG).show()
    fun money(won: Int): String = "₩${"%,d".format(won)}"
}
