package edu.kmu.campustaxi

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import edu.kmu.campustaxi.databinding.ActivityAuthBinding
import edu.kmu.campustaxi.databinding.ActivityWelcomeBinding
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthActivity : AppCompatActivity() {
    private val app get() = application as TaxiApp
    private lateinit var binding: ActivityAuthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (app.cloud.auth?.currentUser != null) { openMain(); return }
        val welcome = ActivityWelcomeBinding.inflate(layoutInflater)
        setContentView(welcome.root)
        welcome.welcomeButton.setOnClickListener { showAuth() }
    }

    private fun showAuth() {
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.configError.text = app.cloud.configError.orEmpty()
        binding.loginButton.setOnClickListener {
            authenticate(register = binding.nameLayout.visibility == View.VISIBLE)
        }
        binding.registerButton.setOnClickListener {
            if (binding.nameLayout.visibility == View.GONE) {
                binding.nameLayout.visibility = View.VISIBLE
                binding.loginButton.text = "Create account"
                binding.registerButton.text = "Back to sign in"
            } else {
                binding.nameLayout.visibility = View.GONE
                binding.loginButton.text = "Sign in"
                binding.registerButton.text = "Create account"
            }
        }
    }

    private fun authenticate(register: Boolean) {
        val email = binding.emailInput.text?.toString()?.trim().orEmpty()
        val password = binding.passwordInput.text?.toString().orEmpty()
        val name = binding.nameInput.text?.toString()?.trim().orEmpty()
        if (email.isBlank() || password.length < 6 || (register && name.isBlank())) {
            Ui.show(binding.root, "Enter a valid email, name, and password (at least 6 characters).")
            return
        }
        val auth = app.cloud.auth
        if (auth == null) {
            if (register) app.preferences.let { store -> lifecycleScope.launch { store.saveProfile(name, email); openMain() } }
            else openMain()
            return
        }
        binding.loginButton.isEnabled = false
        binding.registerButton.isEnabled = false
        lifecycleScope.launch {
            try {
                if (register) {
                    auth.createUserWithEmailAndPassword(email, password).await()
                    app.preferences.saveProfile(name, email)
                } else auth.signInWithEmailAndPassword(email, password).await()
                openMain()
            } catch (error: Exception) {
                binding.loginButton.isEnabled = true
                binding.registerButton.isEnabled = true
                Ui.show(binding.root, error.localizedMessage ?: "Could not sign in")
            }
        }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
