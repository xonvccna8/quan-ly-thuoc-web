package com.appyte.medicine.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.appyte.medicine.MainActivity
import com.appyte.medicine.R
import com.appyte.medicine.ui.doctor.DoctorMainActivity
import com.appyte.medicine.ui.patient.PatientMainActivity
import com.appyte.medicine.ui.pharmacist.PharmacistModeActivity
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class RegisterActivity : AppCompatActivity() {

    private lateinit var etFullName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPhone: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etConfirmPassword: TextInputEditText
    private lateinit var roleGroup: RadioGroup
    private lateinit var btnRegister: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        etFullName = findViewById(R.id.etRegisterFullName)
        etEmail = findViewById(R.id.etRegisterEmail)
        etPhone = findViewById(R.id.etRegisterPhone)
        etPassword = findViewById(R.id.etRegisterPassword)
        etConfirmPassword = findViewById(R.id.etRegisterConfirmPassword)
        roleGroup = findViewById(R.id.roleGroup)
        btnRegister = findViewById(R.id.btnRegister)
        val tvGoLogin = findViewById<TextView>(R.id.tvGoLogin)

        btnRegister.setOnClickListener { doRegister() }
        tvGoLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun doRegister() {
        val fullName = etFullName.text?.toString()?.trim().orEmpty()
        val email = etEmail.text?.toString()?.trim().orEmpty()
        val password = etPassword.text?.toString().orEmpty()
        val confirmPassword = etConfirmPassword.text?.toString().orEmpty()
        val role = if (roleGroup.checkedRadioButtonId == R.id.rbDoctor) {
            AuthService.ROLE_DOCTOR
        } else if (roleGroup.checkedRadioButtonId == R.id.rbPatient) {
            AuthService.ROLE_PATIENT
        } else {
            AuthService.ROLE_PHARMACIST
        }
        val phone = etPhone.text?.toString()?.trim().orEmpty()

        if (fullName.length < 2) {
            UiNotifier.error(findViewById(android.R.id.content), "Họ tên tối thiểu 2 ký tự.")
            return
        }
        if (email.isBlank() || password.isBlank()) {
            UiNotifier.error(findViewById(android.R.id.content), "Vui lòng nhập email và mật khẩu.")
            return
        }
        if (password.length < 6) {
            UiNotifier.error(findViewById(android.R.id.content), "Mật khẩu tối thiểu 6 ký tự.")
            return
        }
        if (password != confirmPassword) {
            UiNotifier.error(findViewById(android.R.id.content), "Mật khẩu xác nhận không khớp.")
            return
        }
        if (role == AuthService.ROLE_PATIENT && phone.length < 9) {
            UiNotifier.error(findViewById(android.R.id.content), "Bệnh nhân cần nhập số điện thoại hợp lệ để nhận đơn.")
            return
        }

        setLoading(true)
        AuthService.register(fullName, email, password, role, phone) { result ->
            runOnUiThread {
                setLoading(false)
                result.fold(
                    onSuccess = {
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
                    },
                    onFailure = { e ->
                        val msg = e.message.orEmpty()
                        val friendly = when {
                            msg.contains("Email đã tồn tại", ignoreCase = true) ||
                                msg.contains("already in use", ignoreCase = true) ->
                                "Email đã tồn tại. Bạn bấm 'Đăng nhập' để vào tài khoản."
                            msg.contains("Permission denied", ignoreCase = true) ->
                                "Firebase Realtime Database đang chặn ghi hồ sơ user. Cần cập nhật Rules."
                            else -> "Đăng ký thất bại: $msg"
                        }
                        UiNotifier.error(findViewById(android.R.id.content), friendly)
                    }
                )
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        btnRegister.isEnabled = !loading
        btnRegister.text = if (loading) "Đang tạo tài khoản..." else "Tạo tài khoản"
        findViewById<View>(R.id.progressRegister).visibility = if (loading) View.VISIBLE else View.GONE
    }
}

