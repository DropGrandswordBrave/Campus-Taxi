package edu.kmu.campustaxi

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import edu.kmu.campustaxi.databinding.FragmentBookBinding
import edu.kmu.campustaxi.databinding.SheetRideBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.launch

class BookFragment : Fragment() {
    private var _binding: FragmentBookBinding? = null
    private val binding get() = _binding!!
    private val app get() = requireActivity().application as TaxiApp
    private val model = BookingModel()
    private var chosenDate = ""
    private var chosenTime = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBookBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val places = Catalog.places.map { it.name }
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, places)
        binding.fromInput.setAdapter(adapter)
        binding.toInput.setAdapter(adapter)
        binding.fromInput.setText(places.first(), false)
        binding.toInput.setText(places.last(), false)
        updateFare()
        binding.fromInput.setOnItemClickListener { _, _, _, _ -> updateFare() }
        binding.toInput.setOnItemClickListener { _, _, _, _ -> updateFare() }
        binding.fromInput.setOnFocusChangeListener { _, hasFocus -> if (!hasFocus) updateFare() }
        binding.toInput.setOnFocusChangeListener { _, hasFocus -> if (!hasFocus) updateFare() }
        binding.dateButton.setOnClickListener { chooseDate() }
        binding.timeButton.setOnClickListener { chooseTime() }
        binding.bookButton.setOnClickListener {
            updateFare()
            showRideSheet()
        }
    }

    private fun updateFare() {
        val from = binding.fromInput.text?.toString().orEmpty()
        val to = binding.toInput.text?.toString().orEmpty()
        val amount = model.estimateFare(from, to)
        binding.fareText.text = "Estimated fare · ${Ui.money(amount)}"
        model.update(from = from, to = to, date = chosenDate, time = chosenTime)
    }

    private fun chooseDate() {
        val calendar = Calendar.getInstance()
        DatePickerDialog(requireContext(), { _, year, month, day ->
            calendar.set(year, month, day)
            chosenDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
            binding.dateButton.text = chosenDate
            updateFare()
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun chooseTime() {
        val now = Calendar.getInstance()
        TimePickerDialog(requireContext(), { _, hour, minute ->
            chosenTime = String.format(Locale.US, "%02d:%02d", hour, minute)
            binding.timeButton.text = chosenTime
            updateFare()
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show()
    }

    private fun showRideSheet() {
        if (!model.isValid()) {
            Ui.show(binding.root, "Choose different pickup and destination locations, date, and time.")
            return
        }
        val sheet = SheetRideBinding.inflate(layoutInflater)
        sheet.rideRoute.text = "${model.state.value.from}  →  ${model.state.value.to}\n${chosenDate} at ${chosenTime}"
        sheet.rideFare.text = "Estimated fare · ${Ui.money(model.state.value.farewon)}"
        val dialog = BottomSheetDialog(requireContext())
        dialog.setContentView(sheet.root)
        sheet.confirmRideButton.setOnClickListener {
            sheet.confirmRideButton.isEnabled = false
            lifecycleScope.launch {
                val state = model.state.value
                val trip = Trip(from = state.from, to = state.to, date = state.date, time = state.time,
                    status = "REQUESTED", farewon = state.farewon)
                val cloudResult = app.cloud.submitBooking(BookingRequest(from = state.from, to = state.to,
                    date = state.date, time = state.time, passengers = state.passengers,
                    note = state.note, farewon = state.farewon))
                if (cloudResult.isSuccess) trip.id = cloudResult.getOrNull().orEmpty()
                else if (app.cloud.auth != null) {
                    sheet.confirmRideButton.isEnabled = true
                    Ui.show(binding.root, cloudResult.exceptionOrNull()?.localizedMessage ?: "Booking failed")
                    return@launch
                } else {
                    trip.id = "local-${System.currentTimeMillis()}"
                    Ui.show(binding.root, "Demo booking saved on this device. Configure Firebase for cloud requests.")
                }
                app.database.tripDao().upsert(TripEntity.from(trip))
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
