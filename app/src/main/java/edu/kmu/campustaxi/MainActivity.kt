package edu.kmu.campustaxi

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import edu.kmu.campustaxi.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var authListener: FirebaseAuth.AuthStateListener? = null
    private val services get() = application as TaxiApp

    override fun onCreate(savedInstanceState: Bundle?) {
        val owner = if (services.configError == null) services.auth.currentUser?.uid else null
        // Never restore signed-in fragments when the session is gone.
        super.onCreate(if (owner == null) null else savedInstanceState)
        if (owner == null) {
            signOutScreen()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.systemPadding()
        binding.toolbar.title = "Campus Taxi"
        binding.toolbar.setNavigationIcon(android.R.drawable.ic_menu_sort_by_size)
        binding.toolbar.navigationContentDescription = "Open menu"
        binding.toolbar.setNavigationOnClickListener { binding.drawer.openDrawer(Gravity.START) }
        binding.nav.setOnItemSelectedListener { item ->
            show(
                when (item.itemId) {
                    R.id.nav_history -> HistoryFragment()
                    R.id.nav_account -> AccountFragment()
                    else -> BookFragment()
                }
            )
            true
        }
        binding.drawerMenu.setNavigationItemSelectedListener { item ->
            binding.drawer.closeDrawers()
            if (item.itemId == R.id.drawer_settings) {
                binding.nav.selectedItemId = R.id.nav_account
            } else {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Campus Taxi")
                    .setMessage(
                        "Keimyung University capstone. Manual pickup requires no location permission. " +
                            "Demo lines are not road directions. No real driver or payment is booked. " +
                            "Map data © OpenStreetMap contributors."
                    )
                    .setPositiveButton("OK", null)
                    .show()
            }
            true
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.drawer.isDrawerOpen(Gravity.START)) {
                    binding.drawer.closeDrawers()
                } else if (binding.nav.selectedItemId != R.id.nav_book) {
                    binding.nav.selectedItemId = R.id.nav_book
                } else {
                    finish()
                }
            }
        })

        if (savedInstanceState == null) show(BookFragment())
        authListener = FirebaseAuth.AuthStateListener { auth ->
            if (!isFinishing && !isDestroyed && auth.currentUser?.uid != owner) signOutScreen()
        }.also(services.auth::addAuthStateListener)
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.beginTransaction().replace(R.id.content, fragment).commit()
    }

    private fun signOutScreen() {
        startActivity(
            Intent(this, AuthActivity::class.java)
                .putExtra(AuthActivity.EXTRA_SIGN_IN, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }

    override fun onDestroy() {
        authListener?.let(services.auth::removeAuthStateListener)
        super.onDestroy()
    }
}
