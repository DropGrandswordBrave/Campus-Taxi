package edu.kmu.campustaxi

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import edu.kmu.campustaxi.databinding.FragmentAccountBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AccountFragment : Fragment() {
    private var _binding: FragmentAccountBinding? = null
    private val binding get() = _binding!!
    private val app get() = requireActivity().application as TaxiApp
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAccountBinding.inflate(inflater, container, false)
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            val profile = app.preferences.profile.first()
            binding.accountName.setText(profile.first)
            binding.accountEmail.setText(app.cloud.auth?.currentUser?.email ?: profile.second)
        }
        binding.saveProfileButton.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                app.preferences.saveProfile(binding.accountName.text?.toString().orEmpty(), binding.accountEmail.text?.toString().orEmpty())
                Ui.show(binding.root, "Profile saved")
            }
        }
        binding.signOutButton.setOnClickListener {
            app.cloud.auth?.signOut()
            startActivity(Intent(requireContext(), AuthActivity::class.java))
            requireActivity().finish()
        }
    }
    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
