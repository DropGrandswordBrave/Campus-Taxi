package edu.kmu.campustaxi

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
import com.google.gson.Gson
import edu.kmu.campustaxi.databinding.FragmentHistoryBinding
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

class HistoryFragment : Fragment() {
    private val model: BookingModel by activityViewModels()
    private val gson = Gson()
    private var renderRows: ((List<HistoryRow>) -> Unit)? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val binding = FragmentHistoryBinding.inflate(inflater, container, false)
        val tabs = binding.tabs
        val info = binding.info
        val list = binding.historyList
        list.layoutManager = LinearLayoutManager(requireContext())
        val adapter = HistoryAdapter { row -> showReceipt(row) }
        list.adapter = adapter
        var allRows = emptyList<HistoryRow>()

        fun update() {
            val completedTab = tabs.selectedTabPosition == 0
            val visible = allRows.filter {
                (gson.fromJson(it.tripJson, Trip::class.java).status == "COMPLETED") == completedTab
            }
            adapter.rows = visible
            adapter.notifyDataSetChanged()
            info.text = if (visible.isEmpty()) "No records in this tab." else "${visible.size} record(s) saved on this device."
        }

        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) = update()
            override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: TabLayout.Tab?) = Unit
        })
        renderRows = { rows ->
            allRows = rows
            update()
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.history.collect { renderRows?.invoke(it) }
            }
        }
    }

    override fun onDestroyView() {
        renderRows = null
        super.onDestroyView()
    }

    private fun showReceipt(row: HistoryRow) {
        val request = gson.fromJson(row.requestJson, Request::class.java)
        val trip = gson.fromJson(row.tripJson, Trip::class.java)
        val details = "Trip: ${row.id}\n${request.pickup}\nTo: ${request.destination}\nRide: ${request.rideId}\n" +
            "Status: ${trip.status}\nSaved: ${DateFormat.getDateTimeInstance().format(Date(row.savedAt))}\n" +
            if (trip.status == "COMPLETED") {
                "Accepted fare: ${trip.fareWon} KRW\nDEMO payment: ${if (row.paid) "Paid" else "Pending"}\nNo money is charged."
            } else {
                "No payment or receipt for this outcome."
            }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Trip record")
            .setMessage(details)
            .setNegativeButton("Close", null)
        if (trip.status == "COMPLETED" && !row.paid) {
            dialog.setPositiveButton("Simulate paid") { _, _ -> model.pay(row, fail = false) }
            dialog.setNeutralButton("Simulate failure") { _, _ ->
                model.pay(row, fail = true)
                Toast.makeText(requireContext(), "Demo payment failed. Reopen this record to retry.", Toast.LENGTH_LONG).show()
            }
        }
        dialog.show()
    }
}

class HistoryAdapter(private val open: (HistoryRow) -> Unit) : RecyclerView.Adapter<HistoryAdapter.Holder>() {
    var rows: List<HistoryRow> = emptyList()

    class Holder(val text: TextView) : RecyclerView.ViewHolder(text)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_history, parent, false) as TextView
    )

    override fun getItemCount() = rows.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val row = rows[position]
        val trip = Gson().fromJson(row.tripJson, Trip::class.java)
        holder.text.text = "${trip.status} · ${row.id}\n${DateFormat.getDateTimeInstance().format(Date(row.savedAt))}"
        holder.text.setOnClickListener { open(row) }
        holder.text.contentDescription = "Trip ${trip.status}, request ${row.id}. Open receipt."
    }
}
