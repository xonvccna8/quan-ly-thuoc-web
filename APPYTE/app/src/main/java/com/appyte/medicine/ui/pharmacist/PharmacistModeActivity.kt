package com.appyte.medicine.ui.pharmacist

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.appyte.medicine.MainActivity
import com.appyte.medicine.R
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.ui.auth.LoginActivity
import com.appyte.medicine.ui.doctor.DoctorMainActivity
import com.google.android.material.button.MaterialButton

class PharmacistModeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pharmacist_mode)

        val uid = AuthService.currentUserId()
        if (uid.isNullOrBlank()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        AuthService.resolveRole(uid) { roleResult ->
            runOnUiThread {
                val role = roleResult.getOrNull() ?: AuthService.ROLE_PHARMACIST
                if (role == AuthService.ROLE_DOCTOR) {
                    startActivity(Intent(this, DoctorMainActivity::class.java))
                    finish()
                }
            }
        }

        findViewById<MaterialButton>(R.id.btnModeService).setOnClickListener {
            openMainByMode(PharmacistModeManager.MODE_SERVICE)
        }
        findViewById<MaterialButton>(R.id.btnModeBHYT).setOnClickListener {
            openMainByMode(PharmacistModeManager.MODE_BHYT)
        }
        findViewById<MaterialButton>(R.id.btnPharmacistLogoutFromMode).setOnClickListener {
            AuthService.signOut()
            startActivity(
                Intent(this, LoginActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
            )
            finish()
        }
    }

    private fun openMainByMode(mode: String) {
        PharmacistModeManager.saveMode(this, mode)
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                putExtra(EXTRA_SELECTED_MODE, mode)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
        )
        finish()
    }

    companion object {
        const val EXTRA_SELECTED_MODE = "extra_selected_mode"
    }
}

