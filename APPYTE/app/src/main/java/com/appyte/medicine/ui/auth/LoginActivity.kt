package com.appyte.medicine.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.appyte.medicine.MainActivity
import com.appyte.medicine.R
import com.appyte.medicine.ui.doctor.DoctorMainActivity
import com.appyte.medicine.ui.patient.PatientMainActivity
import com.appyte.medicine.ui.pharmacist.PharmacistModeActivity
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText

class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etEmail = findViewById(R.id.etLoginEmail)
        etPassword = findViewById(R.id.etLoginPassword)
        btnLogin = findViewById(R.id.btnLogin)
        val tvRegister = findViewById<TextView>(R.id.tvGoRegister)
        val tvForgotPassword = findViewById<TextView>(R.id.tvForgotPassword)

        btnLogin.setOnClickListener { doLogin() }
        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        tvForgotPassword.setOnClickListener { showForgotPasswordDialog() }
    }

    private fun doLogin() {
        val email = etEmail.text?.toString()?.trim().orEmpty()
        val password = etPassword.text?.toString().orEmpty()
        if (email.isBlank() || password.isBlank()) {
            UiNotifier.error(findViewById(android.R.id.content), "Vui lòng nhập email và mật khẩu.")
            return
        }

        setLoading(true)
        AuthService.login(email, password) { result ->
            runOnUiThread {
                result.fold(
                    onSuccess = { uid ->
                        routeByRole(uid)
                    },
                    onFailure = { e ->
                        setLoading(false)
                        UiNotifier.error(findViewById(android.R.id.content), "Đăng nhập thất bại: ${e.message}")
                    }
                )
            }
        }
    }

    private fun routeByRole(uid: String) {
        AuthService.resolveRole(uid) { roleResult ->
            runOnUiThread {
                setLoading(false)
                val role = roleResult.getOrNull() ?: AuthService.ROLE_PHARMACIST
                val target = if (role == AuthService.ROLE_DOCTOR) {
                    DoctorMainActivity::class.java
                } else if (role == AuthService.ROLE_PATIENT) {
                    PatientMainActivity::class.java
                } else {
                    PharmacistModeActivity::class.java
                }
                startActivity(
                    Intent(this, target).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    }
                )
                finish()
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        btnLogin.isEnabled = !loading
        btnLogin.text = if (loading) "Đang đăng nhập..." else "Đăng nhập"
        findViewById<View>(R.id.progressLogin).visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun showForgotPasswordDialog() {
        val input = EditText(this).apply {
            hint = "Nhập email đã đăng ký"
            setText(etEmail.text?.toString().orEmpty())
            setPadding(36, 24, 36, 24)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Khôi phục mật khẩu")
            .setMessage("Hệ thống sẽ gửi email đặt lại mật khẩu.")
            .setView(input)
            .setPositiveButton("Gửi email") { _, _ ->
                val email = input.text?.toString()?.trim().orEmpty()
                if (email.isBlank()) {
                    UiNotifier.error(findViewById(android.R.id.content), "Vui lòng nhập email.")
                    return@setPositiveButton
                }
                AuthService.sendPasswordReset(email) { result ->
                    runOnUiThread {
                        result.fold(
                            onSuccess = {
                                UiNotifier.success(findViewById(android.R.id.content), "Đã gửi email đặt lại mật khẩu.")
                            },
                            onFailure = { e ->
                                UiNotifier.error(findViewById(android.R.id.content), "Không gửi được email: ${e.message}")
                            }
                        )
                    }
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }
}

