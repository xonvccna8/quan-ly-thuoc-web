package com.appyte.medicine.ui.auth

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.appcompat.app.AppCompatActivity
import com.appyte.medicine.MainActivity
import com.appyte.medicine.R
import com.appyte.medicine.ui.doctor.DoctorMainActivity
import com.appyte.medicine.ui.patient.PatientMainActivity
import com.appyte.medicine.ui.pharmacist.PharmacistModeActivity
import com.appyte.medicine.util.UiNotifier
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText

class ProfileActivity : AppCompatActivity() {

    private var currentAvatarKey: String = AuthService.AVATAR_TABLET
    private var currentRole: String = AuthService.ROLE_PHARMACIST

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val etName = findViewById<TextInputEditText>(R.id.etProfileName)
        val tvEmail = findViewById<TextView>(R.id.tvProfileEmail)
        val tvRole = findViewById<TextView>(R.id.tvProfileRole)
        val ivAvatar = findViewById<ImageView>(R.id.ivProfileAvatar)
        val btnSaveName = findViewById<MaterialButton>(R.id.btnSaveProfileName)
        val btnSwitchAvatar = findViewById<MaterialButton>(R.id.btnSwitchAvatar)
        val btnResetPassword = findViewById<MaterialButton>(R.id.btnResetPasswordFromProfile)
        val btnBack = findViewById<MaterialButton>(R.id.btnBackHome)
        val btnLogout = findViewById<MaterialButton>(R.id.btnProfileLogout)

        val uid = AuthService.currentUserId()
        if (uid.isNullOrBlank()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val email = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email ?: ""
        tvEmail.text = email
        AuthService.resolveFullName(uid) { fullName ->
            runOnUiThread { etName.setText(if (fullName.isBlank()) "Người dùng" else fullName) }
        }
        AuthService.resolveRole(uid) { roleResult ->
            runOnUiThread {
                val role = roleResult.getOrNull() ?: AuthService.ROLE_PHARMACIST
                currentRole = role
                tvRole.text = if (role == AuthService.ROLE_DOCTOR) "Bác sỹ" else "Dược sỹ"
                applyAvatarRoleBorder(ivAvatar, role)
            }
        }
        AuthService.resolveAvatarKey(uid) { avatarKey ->
            runOnUiThread {
                currentAvatarKey = avatarKey.ifBlank { AuthService.AVATAR_TABLET }
                applyAvatar(ivAvatar, currentAvatarKey)
            }
        }

        btnSaveName.setOnClickListener {
            val newName = etName.text?.toString()?.trim().orEmpty()
            if (newName.length < 2) {
                UiNotifier.error(findViewById(android.R.id.content), "Họ tên tối thiểu 2 ký tự.")
                return@setOnClickListener
            }
            AuthService.updateFullName(uid, newName) { result ->
                runOnUiThread {
                    result.fold(
                        onSuccess = {
                            UiNotifier.success(findViewById(android.R.id.content), "Đã cập nhật họ tên.")
                        },
                        onFailure = { e ->
                            UiNotifier.error(findViewById(android.R.id.content), "Lỗi cập nhật tên: ${e.message}")
                        }
                    )
                }
            }
        }

        btnSwitchAvatar.setOnClickListener {
            showAvatarPickerDialog(uid, ivAvatar)
        }

        btnResetPassword.setOnClickListener {
            if (email.isBlank()) {
                UiNotifier.error(findViewById(android.R.id.content), "Không tìm thấy email tài khoản.")
                return@setOnClickListener
            }
            AuthService.sendPasswordReset(email) { result ->
                runOnUiThread {
                    result.fold(
                        onSuccess = {
                            UiNotifier.success(findViewById(android.R.id.content), "Đã gửi email đổi mật khẩu.")
                        },
                        onFailure = { e ->
                            UiNotifier.error(findViewById(android.R.id.content), "Không gửi được email: ${e.message}")
                        }
                    )
                }
            }
        }

        btnBack.setOnClickListener {
            AuthService.resolveRole(uid) { roleResult ->
                runOnUiThread {
                    val role = roleResult.getOrNull() ?: AuthService.ROLE_PHARMACIST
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

        btnLogout.setOnClickListener {
            AuthService.signOut()
            startActivity(
                Intent(this, LoginActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
            )
            finish()
        }
    }

    private fun applyAvatar(imageView: ImageView, avatarKey: String) {
        val resId = when (avatarKey) {
            AuthService.AVATAR_CAPSULE -> R.drawable.ic_capsule
            AuthService.AVATAR_INJECTION -> R.drawable.ic_injection
            else -> R.drawable.ic_tablet
        }
        imageView.setImageResource(resId)
    }

    private fun showAvatarPickerDialog(uid: String, avatarView: ImageView) {
        val root = LayoutInflater.from(this).inflate(R.layout.dialog_avatar_picker, null)
        val cardTablet = root.findViewById<MaterialCardView>(R.id.cardAvatarTablet)
        val cardCapsule = root.findViewById<MaterialCardView>(R.id.cardAvatarCapsule)
        val cardInjection = root.findViewById<MaterialCardView>(R.id.cardAvatarInjection)

        fun updateSelection(selected: String) {
            val selectedColor = ContextCompat.getColor(this, R.color.primary)
            val normalColor = ContextCompat.getColor(this, R.color.divider)
            cardTablet.strokeColor = if (selected == AuthService.AVATAR_TABLET) selectedColor else normalColor
            cardCapsule.strokeColor = if (selected == AuthService.AVATAR_CAPSULE) selectedColor else normalColor
            cardInjection.strokeColor = if (selected == AuthService.AVATAR_INJECTION) selectedColor else normalColor
            cardTablet.strokeWidth = if (selected == AuthService.AVATAR_TABLET) 2 else 1
            cardCapsule.strokeWidth = if (selected == AuthService.AVATAR_CAPSULE) 2 else 1
            cardInjection.strokeWidth = if (selected == AuthService.AVATAR_INJECTION) 2 else 1
        }

        updateSelection(currentAvatarKey)
        val dialog = MaterialAlertDialogBuilder(this)
            .setView(root)
            .setNegativeButton("Đóng", null)
            .create()

        fun saveAvatar(avatarKey: String) {
            AuthService.updateAvatarKey(uid, avatarKey) { result ->
                runOnUiThread {
                    result.fold(
                        onSuccess = {
                            currentAvatarKey = avatarKey
                            updateSelection(avatarKey)
                            applyAvatar(avatarView, avatarKey)
                            UiNotifier.success(findViewById(android.R.id.content), "Đã cập nhật avatar.")
                            dialog.dismiss()
                        },
                        onFailure = { e ->
                            UiNotifier.error(findViewById(android.R.id.content), "Không đổi được avatar: ${e.message}")
                        }
                    )
                }
            }
        }

        cardTablet.setOnClickListener { saveAvatar(AuthService.AVATAR_TABLET) }
        cardCapsule.setOnClickListener { saveAvatar(AuthService.AVATAR_CAPSULE) }
        cardInjection.setOnClickListener { saveAvatar(AuthService.AVATAR_INJECTION) }
        dialog.show()
        root.alpha = 0f
        root.scaleX = 0.92f
        root.scaleY = 0.92f
        root.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(180)
            .start()
    }

    private fun applyAvatarRoleBorder(avatarView: ImageView, role: String) {
        val strokeColor = if (role == AuthService.ROLE_DOCTOR) {
            ContextCompat.getColor(this, R.color.status_warning_dark)
        } else {
            ContextCompat.getColor(this, R.color.primary)
        }
        avatarView.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ContextCompat.getColor(this@ProfileActivity, R.color.accent_light))
            setStroke((2 * resources.displayMetrics.density).toInt(), strokeColor)
        }
        avatarView.imageTintList = android.content.res.ColorStateList.valueOf(strokeColor)
    }
}

