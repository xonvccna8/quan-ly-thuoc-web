package com.appyte.medicine.ui.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.database.FirebaseDatabase

object AuthService {
    const val AVATAR_TABLET = "tablet"
    const val AVATAR_CAPSULE = "capsule"
    const val AVATAR_INJECTION = "injection"

    const val ROLE_DOCTOR = "DOCTOR"
    const val ROLE_PHARMACIST = "PHARMACIST"
    const val ROLE_PATIENT = "PATIENT"

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance().reference.child("users")

    fun currentUserId(): String? = auth.currentUser?.uid

    fun signOut() = auth.signOut()

    fun register(
        fullName: String,
        email: String,
        password: String,
        role: String,
        phone: String,
        onResult: (Result<String>) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid
                if (uid.isNullOrBlank()) {
                    onResult(Result.failure(IllegalStateException("Không tạo được người dùng.")))
                    return@addOnSuccessListener
                }
                val profile = hashMapOf(
                    "fullName" to fullName.trim(),
                    "email" to email.trim().lowercase(),
                    "role" to role,
                    "avatarKey" to if (role == ROLE_DOCTOR) AVATAR_INJECTION else AVATAR_TABLET,
                    "phone" to phone.trim(),
                    "createdAt" to System.currentTimeMillis()
                )
                db.child(uid)
                    .setValue(profile)
                    .addOnSuccessListener { onResult(Result.success(uid)) }
                    .addOnFailureListener { e ->
                        rollbackCreatedUser {
                            val friendly = when {
                                e.message?.contains("Permission denied", ignoreCase = true) == true ->
                                    IllegalStateException(
                                        "Không thể lưu hồ sơ người dùng trên Firebase Realtime Database (Permission denied). " +
                                            "Hãy cập nhật Rules để cho phép user ghi /users/{uid}.",
                                        e
                                    )
                                else -> e
                            }
                            onResult(Result.failure(friendly))
                        }
                    }
            }
            .addOnFailureListener { e ->
                val friendly = when (e) {
                    is FirebaseAuthUserCollisionException -> IllegalStateException(
                        "Email đã tồn tại. Vui lòng đăng nhập hoặc dùng email khác.",
                        e
                    )
                    else -> e
                }
                onResult(Result.failure(friendly))
            }
    }

    fun login(
        email: String,
        password: String,
        onResult: (Result<String>) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid
                if (uid.isNullOrBlank()) {
                    onResult(Result.failure(IllegalStateException("Không đăng nhập được.")))
                } else {
                    ensureUserProfile(uid) { ensureResult ->
                        ensureResult.fold(
                            onSuccess = { onResult(Result.success(uid)) },
                            onFailure = { e -> onResult(Result.failure(e)) }
                        )
                    }
                }
            }
            .addOnFailureListener { e -> onResult(Result.failure(e)) }
    }

    fun sendPasswordReset(
        email: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        auth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { e -> onResult(Result.failure(e)) }
    }

    fun resolveRole(uid: String, onResult: (Result<String>) -> Unit) {
        db.child(uid)
            .get()
            .addOnSuccessListener { snapshot ->
                val role = (snapshot.child("role").getValue(String::class.java) ?: ROLE_PHARMACIST).uppercase()
                onResult(Result.success(role))
            }
            .addOnFailureListener { e -> onResult(Result.failure(e)) }
    }

    fun resolveFullName(uid: String, onResult: (String) -> Unit) {
        db.child(uid)
            .get()
            .addOnSuccessListener { snapshot ->
                onResult(snapshot.child("fullName").getValue(String::class.java).orEmpty())
            }
            .addOnFailureListener { onResult("") }
    }

    fun resolvePhone(uid: String, onResult: (String) -> Unit) {
        db.child(uid)
            .get()
            .addOnSuccessListener { snapshot ->
                onResult(snapshot.child("phone").getValue(String::class.java).orEmpty())
            }
            .addOnFailureListener { onResult("") }
    }

    fun resolveAvatarKey(uid: String, onResult: (String) -> Unit) {
        db.child(uid)
            .get()
            .addOnSuccessListener { snapshot ->
                onResult(snapshot.child("avatarKey").getValue(String::class.java).orEmpty())
            }
            .addOnFailureListener { onResult("") }
    }

    fun updateFullName(uid: String, fullName: String, onResult: (Result<Unit>) -> Unit) {
        db.child(uid).child("fullName")
            .setValue(fullName.trim())
            .addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { e -> onResult(Result.failure(e)) }
    }

    fun updateAvatarKey(uid: String, avatarKey: String, onResult: (Result<Unit>) -> Unit) {
        db.child(uid).child("avatarKey")
            .setValue(avatarKey)
            .addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { e -> onResult(Result.failure(e)) }
    }

    private fun rollbackCreatedUser(onDone: () -> Unit) {
        val user = auth.currentUser
        if (user == null) {
            auth.signOut()
            onDone()
            return
        }
        user.delete().addOnCompleteListener {
            auth.signOut()
            onDone()
        }
    }

    private fun ensureUserProfile(uid: String, onResult: (Result<Unit>) -> Unit) {
        db.child(uid).get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    onResult(Result.success(Unit))
                    return@addOnSuccessListener
                }
                val user = auth.currentUser
                val fallbackProfile = hashMapOf(
                    "fullName" to (user?.displayName ?: "Người dùng"),
                    "email" to (user?.email?.trim()?.lowercase().orEmpty()),
                    "role" to ROLE_PHARMACIST,
                    "avatarKey" to AVATAR_TABLET,
                    "phone" to "",
                    "createdAt" to System.currentTimeMillis()
                )
                db.child(uid).setValue(fallbackProfile)
                    .addOnSuccessListener { onResult(Result.success(Unit)) }
                    .addOnFailureListener { e ->
                        onResult(
                            Result.failure(
                                IllegalStateException(
                                    "Đăng nhập được nhưng không tạo được hồ sơ người dùng trên Realtime Database. " +
                                        "Vui lòng kiểm tra Rules.",
                                    e
                                )
                            )
                        )
                    }
            }
            .addOnFailureListener { e -> onResult(Result.failure(e)) }
    }
}

