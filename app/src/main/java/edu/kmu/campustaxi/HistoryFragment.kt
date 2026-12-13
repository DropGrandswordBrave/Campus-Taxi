package edu.kmu.campustaxi

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.fragment.app.Fragment
import android.os.Bundle
import android.view.View
import edu.kmu.campustaxi.databinding.FragmentHistoryBinding
import edu.kmu.campustaxi.databinding.ItemHistoryBinding
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class HistoryFragment : Fragment() {
    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val app get() = requireActivity().application as TaxiApp
    private val adapter = TripAdapter()
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.historyList.layoutManager = LinearLayoutManager(requireContext())
        binding.historyList.adapter = adapter
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { app.cloud.loadTrips() }.getOrDefault(emptyList()).forEach { trip ->
                if (trip.id.isNotBlank()) app.database.tripDao().upsert(TripEntity.from(trip))
            }
            app.database.tripDao().observeTrips().collectLatest { trips ->
                adapter.submit(trips.map { it.asTrip() })
                binding.historyEmpty.visibility = if (trips.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }
    override fun onDestroyView() { super.onDestroyView(); _binding = null }

    private class TripAdapter : RecyclerView.Adapter<TripAdapter.Holder>() {
        private var items = emptyList<Trip>()
        fun submit(value: List<Trip>) { items = value; notifyDataSetChanged() }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(items[position])
        class Holder(private val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(trip: Trip) {
                binding.historyRoute.text = "${trip.from}  →  ${trip.to}"
                binding.historyDate.text = "${trip.date} · ${trip.time}"
                binding.historyStatus.text = Domain.normalizeStatus(trip.status)
                binding.historyFare.text = Ui.money(trip.farewon)
            }
        }
    }
}
