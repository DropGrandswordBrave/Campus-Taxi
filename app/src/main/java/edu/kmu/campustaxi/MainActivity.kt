package edu.kmu.campustaxi

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.core.view.GravityCompat
import edu.kmu.campustaxi.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { binding.drawerLayout.openDrawer(GravityCompat.START) }
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_book -> show(BookFragment(), "Book a ride")
                R.id.nav_history -> show(HistoryFragment(), "Trip history")
                R.id.nav_account -> show(AccountFragment(), "My account")
                else -> false
            }
        }
        binding.navigationView.setNavigationItemSelectedListener { item ->
            binding.bottomNavigation.selectedItemId = when (item.itemId) {
                R.id.drawer_history -> R.id.nav_history
                R.id.drawer_account -> R.id.nav_account
                else -> R.id.nav_book
            }
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            true
        }
        if (savedInstanceState == null) {
            binding.bottomNavigation.selectedItemId = R.id.nav_book
        }
    }

    private fun show(fragment: Fragment, title: String): Boolean {
        supportFragmentManager.beginTransaction().replace(R.id.fragmentContainer, fragment).commit()
        binding.toolbar.title = title
        return true
    }
}
