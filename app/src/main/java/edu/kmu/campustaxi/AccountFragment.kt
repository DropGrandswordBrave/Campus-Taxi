package edu.kmu.campustaxi

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import edu.kmu.campustaxi.databinding.FragmentAccountBinding
import kotlinx.coroutines.launch

class AccountFragment : Fragment() {
    private val model: BookingModel by activityViewModels()
    private var renderLargeText: ((Boolean) -> Unit)? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val app = requireActivity().application as TaxiApp
        val binding = FragmentAccountBinding.inflate(inflater, container, false)
        binding.email.text = app.auth.currentUser?.email ?: "Signed out"
        binding.uid.text = "UID: ${model.uid}"
        binding.largeText.setOnCheckedChangeListener { _, enabled -> model.large(enabled) }
        renderLargeText = { enabled ->
            if (binding.largeText.isChecked != enabled) binding.largeText.isChecked = enabled
            binding.sample.textSize = if (enabled) 22f else 16f
        }
        binding.signOut.setOnClickListener { app.auth.signOut() }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.largeText.collect { renderLargeText?.invoke(it) }
            }
        }
    }

    override fun onDestroyView() {
        renderLargeText = null
        super.onDestroyView()
    }
}
