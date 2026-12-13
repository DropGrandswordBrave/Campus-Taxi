package edu.kmu.campustaxi

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import edu.kmu.campustaxi.databinding.FragmentBookBinding
import edu.kmu.campustaxi.databinding.SheetRideBinding
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.annotations.PolylineOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

class BookFragment : Fragment() {
    private val model: BookingModel by activityViewModels()
    private var bindingRef: FragmentBookBinding? = null
    private val binding get() = checkNotNull(bindingRef)
    private var mapView: MapView? = null
    private var map: MapLibreMap? = null
    private var renderState: ((BookingState) -> Unit)? = null
    private var resizeStatus: ((Boolean) -> Unit)? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext().applicationContext
        // MapLibre must be initialized before XML inflation constructs the MapView.
        MapLibre.getInstance(context)
        val b = FragmentBookBinding.inflate(inflater, container, false)
        bindingRef = b
        val root = b.root

        mapView = b.mapView.also { view ->
            view.onCreate(savedInstanceState)
            view.getMapAsync { loadedMap ->
                if (bindingRef?.mapView !== view) return@getMapAsync
                map = loadedMap
                loadedMap.setStyle(Style.Builder().fromJson(MapConfig.rasterStyleJson())) {
                    if (bindingRef?.mapView !== view) return@setStyle
                    loadedMap.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(MapConfig.CENTER_LATITUDE, MapConfig.CENTER_LONGITUDE))
                        .zoom(MapConfig.CENTER_ZOOM)
                        .build()
                    draw(model.state.value)
                }
            }
        }

        val draft = model.state.value.draft
        val pickup = configureSpinner(b.pickup, draft.pickup) { selected ->
            val current = model.state.value.draft
            if (selected != current.pickup) model.change(current.copy(pickup = selected))
        }
        val destination = configureSpinner(b.destination, draft.destination) { selected ->
            val current = model.state.value.draft
            if (selected != current.destination) model.change(current.copy(destination = selected))
        }
        val count = b.count
        val minus = b.minus
        val plus = b.plus
        minus.setOnClickListener {
            val current = model.state.value.draft
            model.change(current.copy(passengers = (current.passengers - 1).coerceAtLeast(1)))
        }
        plus.setOnClickListener {
            val current = model.state.value.draft
            model.change(current.copy(passengers = (current.passengers + 1).coerceAtMost(4)))
        }
        b.ride.setOnClickListener { chooseRide() }
        b.preview.setOnClickListener { model.preview() }
        val status = b.status
        status.setTextIsSelectable(true)
        b.book.setOnClickListener { model.book() }
        b.cancel.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Cancel this ride?")
                .setMessage("The dispatcher must accept your request. No real ride has been booked.")
                .setNegativeButton("Keep ride", null)
                .setPositiveButton("Request cancellation") { _, _ -> model.cancel() }
                .show()
        }
        b.again.setOnClickListener { model.newBooking() }

        renderState = { state ->
            count.text = "Passengers: ${state.draft.passengers} / 4"
            b.ride.text = "Ride: ${rides[state.draft.ride].label}"
            val inputsEnabled = state.id == null && !state.busy
            pickup.isEnabled = inputsEnabled
            destination.isEnabled = inputsEnabled
            listOf(minus, plus, b.ride, b.preview).forEach { it.isEnabled = inputsEnabled }
            b.progress.visibility = if (state.busy) View.VISIBLE else View.GONE
            b.quote.text = state.route?.let {
                "${it.source}\n${it.metres} metres · ${it.seconds / 60} min\nEstimate: ${fare(rides[state.draft.ride].base, it.metres)} KRW"
            } ?: "No current quote"
            status.text =
                "${state.message}\nRequest ID: ${state.id ?: "not submitted"}\nLast received trip: ${state.trip?.status ?: "not received"}" +
                    "\nDriver: ${state.trip?.driver ?: "not assigned"}\nDispatcher note: ${state.trip?.note.orEmpty()}" +
                    "\nDispatch and payment are simulated."
            b.book.text = if (state.id == null) "Book ride" else "Retry / reconcile"
            b.book.isEnabled = !state.busy && (state.route != null || state.id != null) && state.trip?.status !in terminalStatuses
            b.cancel.visibility =
                if (state.id != null && canCancel(state.trip?.status ?: "SEARCHING")) View.VISIBLE else View.GONE
            b.cancel.isEnabled = !state.busy
            b.again.visibility = if (state.trip?.status in terminalStatuses) View.VISIBLE else View.GONE
            draw(state)
        }
        resizeStatus = { large -> status.textSize = if (large) 22f else 16f }
        return root
    }

    private fun configureSpinner(spinner: Spinner, selected: Int, onSelected: (Int) -> Unit): Spinner {
        spinner.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            Catalog.places.map { it.label }
        )
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                onSelected(position)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        spinner.setSelection(selected, false)
        return spinner
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { model.state.collect { renderState?.invoke(it) } }
                launch { model.largeText.collect { resizeStatus?.invoke(it) } }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun draw(state: BookingState) {
        val currentMap = map ?: return
        if (currentMap.style == null) return

        // Clearing first removes stale markers and route lines after every draft or quote update.
        currentMap.clear()
        val pickup = Catalog.places[state.draft.pickup]
        val destination = Catalog.places[state.draft.destination]
        currentMap.addMarker(MarkerOptions().position(LatLng(pickup.lat, pickup.lon)).title("Pickup"))
        currentMap.addMarker(MarkerOptions().position(LatLng(destination.lat, destination.lon)).title("Destination"))
        state.route?.let { route ->
            val line = PolylineOptions().color(Color.rgb(0, 140, 149)).width(5f)
            route.points.forEach { point -> line.add(LatLng(point.lat, point.lon)) }
            currentMap.addPolyline(line)
        }
    }

    private fun chooseRide() {
        val dialog = BottomSheetDialog(requireContext())
        val sheet = SheetRideBinding.inflate(layoutInflater)
        var selected = model.state.value.draft.ride
        sheet.standard.text = "${rides[0].label} · base ${rides[0].base} KRW"
        sheet.large.text = "${rides[1].label} · base ${rides[1].base} KRW"
        sheet.rideGroup.check(if (selected == 0) R.id.standard else R.id.large)
        sheet.rideGroup.setOnCheckedChangeListener { _, checked ->
            selected = if (checked == R.id.standard) 0 else 1
        }
        sheet.confirmRide.setOnClickListener {
            model.change(model.state.value.draft.copy(ride = selected))
            dialog.dismiss()
        }
        sheet.keepRide.setOnClickListener { dialog.dismiss() }
        dialog.setContentView(sheet.root)
        dialog.show()
    }

    override fun onStart() {
        super.onStart()
        mapView?.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView?.onResume()
    }

    override fun onPause() {
        mapView?.onPause()
        super.onPause()
    }

    override fun onStop() {
        mapView?.onStop()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView?.onSaveInstanceState(outState)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView?.onLowMemory()
    }

    override fun onDestroyView() {
        renderState = null
        resizeStatus = null
        map = null
        mapView?.onDestroy()
        mapView = null
        bindingRef = null
        super.onDestroyView()
    }
}
