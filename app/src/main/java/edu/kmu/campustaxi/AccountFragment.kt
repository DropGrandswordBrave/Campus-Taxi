package edu.kmu.campustaxi

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import edu.kmu.campustaxi.databinding.FragmentAccountBinding
import kotlinx.coroutines.launch

class AccountFragment : Fragment(R.layout.fragment_account) {
    private val model: BookingModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val app = requireActivity().application as TaxiApp
        val user = app.auth.currentUser ?: return // MainActivity handles session loss.
        val binding = FragmentAccountBinding.bind(view)
        binding.email.text = user.email ?: "Email unavailable"
        binding.uid.text = "UID: ${user.uid}"
        // Only user clicks write to DataStore, never rendering a saved preference.
        binding.largeText.setOnClickListener { model.large(binding.largeText.isChecked) }
        binding.signOut.setOnClickListener { app.auth.signOut() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.largeText.collect { enabled ->
                    binding.largeText.isChecked = enabled
                    binding.sample.textSize = if (enabled) 22f else 16f
                }
            }
        }
    }
}
