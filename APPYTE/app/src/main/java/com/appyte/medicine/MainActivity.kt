package com.appyte.medicine

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.appyte.medicine.ui.aid.AidFragment
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.ui.auth.LoginActivity
import com.appyte.medicine.ui.doctor.DoctorMainActivity
import com.appyte.medicine.ui.home.HomeFragment
import com.appyte.medicine.ui.list.MedicineListFragment
import com.appyte.medicine.ui.patient.PatientMainActivity
import com.appyte.medicine.ui.pharmacist.PharmacistModeActivity
import com.appyte.medicine.ui.pharmacist.PharmacistModeManager
import com.appyte.medicine.ui.report.ReportFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Guard access by auth state and role.
        val uid = AuthService.currentUserId()
        if (uid.isNullOrBlank()) {
            startActivity(android.content.Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        AuthService.resolveRole(uid) { result ->
            val role = result.getOrNull() ?: AuthService.ROLE_PHARMACIST
            if (role == AuthService.ROLE_DOCTOR) {
                runOnUiThread {
                    startActivity(android.content.Intent(this, DoctorMainActivity::class.java))
                    finish()
                }
            } else if (role == AuthService.ROLE_PATIENT) {
                runOnUiThread {
                    startActivity(android.content.Intent(this, PatientMainActivity::class.java))
                    finish()
                }
            } else {
                val incomingMode = intent.getStringExtra(PharmacistModeActivity.EXTRA_SELECTED_MODE)
                if (!incomingMode.isNullOrBlank()) {
                    PharmacistModeManager.saveMode(this, incomingMode)
                }
                if (!PharmacistModeManager.hasModeSelected(this)) {
                    runOnUiThread {
                        startActivity(android.content.Intent(this, PharmacistModeActivity::class.java))
                        finish()
                    }
                }
            }
        }

        setContentView(R.layout.activity_main)

        requestNotificationPermission()

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        // Load default fragment
        if (savedInstanceState == null) {
            loadFragment(HomeFragment())
        }

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    loadFragment(HomeFragment())
                    true
                }
                R.id.nav_list -> {
                    loadFragment(MedicineListFragment())
                    true
                }
                R.id.nav_aid -> {
                    loadFragment(AidFragment())
                    true
                }
                R.id.nav_report -> {
                    loadFragment(ReportFragment())
                    true
                }
                else -> false
            }
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or not, we continue */ }
}
