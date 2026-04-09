package com.appyte.medicine

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AlphaAnimation
import android.view.animation.AnimationSet
import android.view.animation.ScaleAnimation
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.ui.auth.LoginActivity
import com.appyte.medicine.ui.doctor.DoctorMainActivity
import com.appyte.medicine.ui.patient.PatientMainActivity
import com.appyte.medicine.ui.pharmacist.PharmacistModeActivity

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logo = findViewById<ImageView>(R.id.ivLogo)
        val appName = findViewById<TextView>(R.id.tvAppName)
        val tagline = findViewById<TextView>(R.id.tvTagline)

        // Animate logo
        val logoAnimation = AnimationSet(true).apply {
            addAnimation(AlphaAnimation(0f, 1f).apply { duration = 1000 })
            addAnimation(ScaleAnimation(0.5f, 1f, 0.5f, 1f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f).apply { duration = 1000 })
        }
        logo.startAnimation(logoAnimation)

        // Animate app name with delay
        val nameAnimation = AlphaAnimation(0f, 1f).apply {
            duration = 800
            startOffset = 500
        }
        appName.startAnimation(nameAnimation)

        // Animate tagline with delay
        val taglineAnimation = AlphaAnimation(0f, 1f).apply {
            duration = 800
            startOffset = 800
        }
        tagline.startAnimation(taglineAnimation)

        // Navigate after delay and route by Firebase auth role
        Handler(Looper.getMainLooper()).postDelayed({
            routeAfterSplash()
        }, 2500)
    }

    private fun routeAfterSplash() {
        val uid = AuthService.currentUserId()
        if (uid.isNullOrBlank()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        AuthService.resolveRole(uid) { result ->
            runOnUiThread {
                val role = result.getOrNull() ?: AuthService.ROLE_PHARMACIST
                val target = if (role == AuthService.ROLE_DOCTOR) {
                    DoctorMainActivity::class.java
                } else if (role == AuthService.ROLE_PATIENT) {
                    PatientMainActivity::class.java
                } else {
                    PharmacistModeActivity::class.java
                }
                startActivity(Intent(this, target))
                finish()
            }
        }
    }
}
