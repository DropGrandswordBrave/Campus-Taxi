package edu.kmu.campustaxi

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import edu.kmu.campustaxi.databinding.ActivityAuthBinding
import edu.kmu.campustaxi.databinding.ActivityWelcomeBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_SIGN_IN = "edu.kmu.campustaxi.SIGN_IN"
        private const val STATE_REGISTER = "register"
    }

    private val services get() = application as TaxiApp
    private var registrationForm: Boolean? = null
    private val backToWelcome = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = welcome()
    }
    private val sessionListener = FirebaseAuth.AuthStateListener { auth ->
        if (auth.currentUser != null && !isFinishing && !isDestroyed) enter()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, backToWelcome)
        when {
            services.configError != null -> welcome()
            services.auth.currentUser != null -> enter()
            savedInstanceState?.containsKey(STATE_REGISTER) == true ->
                form(savedInstanceState.getBoolean(STATE_REGISTER))
            savedInstanceState == null && intent.getBooleanExtra(EXTRA_SIGN_IN, false) ->
                form(register = false)
            else -> welcome()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        registrationForm?.let { outState.putBoolean(STATE_REGISTER, it) }
        super.onSaveInstanceState(outState)
    }

    override fun onStart() {
        super.onStart()
        // Firebase can finish a request after the submitting activity was recreated.
        if (!isFinishing && services.configError == null) services.auth.addAuthStateListener(sessionListener)
    }

    override fun onStop() {
        if (services.configError == null) services.auth.removeAuthStateListener(sessionListener)
        super.onStop()
    }

    private fun enter() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun welcome() {
        registrationForm = null
        backToWelcome.isEnabled = false
        val binding = ActivityWelcomeBinding.inflate(layoutInflater)
        binding.signIn.setOnClickListener { form(register = false) }
        binding.register.setOnClickListener { form(register = true) }
        binding.configError.text = services.configError.orEmpty()
        setContentView(binding.root)
        binding.root.systemPadding()
    }

    private fun form(register: Boolean) {
        registrationForm = register
        backToWelcome.isEnabled = true
        val binding = ActivityAuthBinding.inflate(layoutInflater)
        binding.formTitle.text = if (register) "Create account" else "Sign in"
        binding.confirmationBox.visibility = if (register) View.VISIBLE else View.GONE
        val email = Field(binding.emailBox, binding.email)
        val password = Field(binding.passwordBox, binding.password)
        val confirmation = if (register) Field(binding.confirmationBox, binding.confirmation) else null
        val status = binding.authStatus
        val submit = binding.submit
        var busy = false
        fun setBusy(value: Boolean) {
            busy = value
            backToWelcome.isEnabled = !value
            submit.isEnabled = !value
            binding.reset.isEnabled = !value
        }

        submit.text = if (register) "Register" else "Sign in"
        submit.setOnClickListener {
            if (busy) return@setOnClickListener
            status.text = ""
            email.box.error = null
            password.box.error = null
            confirmation?.box?.error = null
            val address = email.edit.text.toString().trim()
            val secret = password.edit.text.toString()
            when {
                !android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches() ->
                    email.box.error = "Enter a valid email"
                secret.isEmpty() -> password.box.error = "Enter your password"
                register && secret != confirmation?.edit?.text.toString() ->
                    confirmation?.box?.error = "Passwords do not match"
                services.configError != null -> status.text = services.configError
                else -> lifecycleScope.launch {
                    setBusy(true)
                    status.text = "Please wait..."
                    try {
                        if (register) services.auth.createUserWithEmailAndPassword(address, secret).await()
                        else services.auth.signInWithEmailAndPassword(address, secret).await()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        val code = when (error) {
                            is FirebaseNetworkException -> "ERROR_NETWORK_REQUEST_FAILED"
                            is FirebaseTooManyRequestsException -> "ERROR_TOO_MANY_REQUESTS"
                            is FirebaseAuthException -> error.errorCode
                            else -> null
                        }
                        status.text = authFailureMessage(code, error.message, register)
                    } finally {
                        setBusy(false)
                    }
                }
            }
        }

        binding.reset.setOnClickListener {
            if (busy) return@setOnClickListener
            val address = email.edit.text.toString().trim()
            if (services.configError == null && android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
                lifecycleScope.launch {
                    setBusy(true)
                    status.text = "Please wait..."
                    try {
                        services.auth.sendPasswordResetEmail(address).await()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        // Keep reset feedback neutral so account existence is not disclosed.
                    } finally {
                        setBusy(false)
                    }
                    status.text = "If this address can receive a reset, check its inbox. You can retry after checking connectivity."
                }
            } else {
                email.box.error = "Enter a valid email and finish Firebase setup"
            }
        }

        binding.switchForm.text = if (register) "Already registered? Sign in" else "Create account"
        binding.switchForm.setOnClickListener { if (!busy) form(!register) }
        binding.welcome.setOnClickListener { if (!busy) welcome() }
        setContentView(binding.root)
        binding.root.systemPadding()
    }
}
