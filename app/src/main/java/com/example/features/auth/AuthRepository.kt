package com.example.features.auth

import android.util.Patterns
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.core.model.FontScaleOption
import com.example.core.model.StatusPrivacy
import com.example.core.model.ThemeMode
import com.example.core.model.WhoCanMessage
import com.google.firebase.FirebaseException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

class AuthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    fun cleanUsername(raw: String): String {
        return raw.trim().removePrefix("@").trim()
    }

    fun normalizeUsername(raw: String, locale: Locale = Locale.ROOT): String {
        return raw.trim()
            .removePrefix("@")
            .trim()
            .lowercase(locale)
            .replace("\u0307", "")
    }

    private fun buildUsernameLookupCandidates(rawUsername: String): List<String> {
        val cleaned = cleanUsername(rawUsername)
        if (cleaned.isEmpty()) return emptyList()
        return listOf(
            normalizeUsername(cleaned, Locale.ROOT),
            cleaned.lowercase(Locale.ROOT),
            cleaned.lowercase(Locale("tr", "TR")),
            cleaned.lowercase(Locale.US),
            cleaned
        ).distinct().filter { isValidUsernameFormat(it) }
    }

    private suspend fun resolveEmailForUsername(rawUsername: String): String? {
        for (candidate in buildUsernameLookupCandidates(rawUsername)) {
            val snap = db.collection("usernames").document(candidate).get().await()
            if (snap.exists()) {
                val email = snap.getString("email")?.trim()
                if (!email.isNullOrEmpty()) return email
            }
        }
        return null
    }

    fun isValidUsernameFormat(username: String): Boolean {
        val cleaned = cleanUsername(username)
        if (cleaned.length !in 3..30) return false
        if (cleaned == "." || cleaned == ".." || (cleaned.startsWith("__") && cleaned.endsWith("__"))) return false
        return cleaned.all { ch ->
            ch == '_' ||
                ch == '.' ||
                ch.isLetterOrDigit() ||
                Character.getType(ch) == Character.NON_SPACING_MARK.toInt()
        }
    }

    fun isValidEmailFormat(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
    }

    fun isStrongPassword(password: String): Boolean {
        return password.length >= 8 &&
            password.any { it.isLetter() } &&
            password.any { it.isDigit() }
    }

    suspend fun registerWithEmailAndUsername(
        rawUsername: String,
        rawEmail: String,
        password: String
    ): Result<Unit> {
        val displayUsername = cleanUsername(rawUsername)
        val usernameKey = normalizeUsername(displayUsername)
        val email = rawEmail.trim()

        if (!isValidUsernameFormat(displayUsername)) {
            return Result.failure(IllegalArgumentException("Kullanıcı adı 3-30 karakter olmalı; harf, rakam, '_' ve '.' içerebilir."))
        }
        if (!isValidEmailFormat(email)) {
            return Result.failure(IllegalArgumentException("Lütfen geçerli bir e-posta adresi girin."))
        }
        if (!isStrongPassword(password)) {
            return Result.failure(IllegalArgumentException("Şifreniz en az 8 karakter olmalı ve hem harf hem rakam içermelidir."))
        }

        return try {
            if (resolveEmailForUsername(displayUsername) != null) {
                return Result.failure(IllegalStateException("Bu kullanıcı adı zaten alınmış. Başka bir kullanıcı adı deneyin."))
            }

            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user
                ?: return Result.failure(IllegalStateException("Hesap oluşturulamadı. Lütfen tekrar deneyin."))
            val uid = firebaseUser.uid

            try {
                initializeUserDocuments(
                    uid = uid,
                    username = displayUsername,
                    email = email,
                    displayName = displayUsername,
                    bio = "",
                    firebaseUser = firebaseUser
                )
            } catch (txError: Exception) {
                if (txError is CancellationException) throw txError
                try {
                    firebaseUser.delete().await()
                } catch (_: Exception) {
                }
                if (txError.message?.contains("USERNAME_TAKEN") == true) {
                    return Result.failure(IllegalStateException("Bu kullanıcı adı zaten alınmış."))
                }
                handleFirestoreError(txError, OperationType.WRITE, "users/$uid")
                return Result.failure(IllegalStateException(mapFriendlyAuthError(txError)))
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFriendlyAuthError(e)))
        }
    }

    suspend fun loginWithDemoAccount(demo: DemoAccount): Result<Unit> {
        val username = normalizeUsername(demo.username)
        val email = demo.email.trim()

        return try {
            try {
                val result = auth.signInWithEmailAndPassword(email, demo.password).await()
                val firebaseUser = result.user
                    ?: return Result.failure(IllegalStateException("Demo oturumu açılamadı."))
                val uid = firebaseUser.uid

                val modSnap = runCatching {
                    db.collection("user_moderation").document(uid).get().await()
                }.getOrNull()
                if (modSnap?.getString("status") == "DELETED") {
                    return Result.success(Unit)
                }

                val userSnap = db.collection("users").document(uid).get().await()
                if (!userSnap.exists()) {
                    initializeUserDocuments(
                        uid = uid,
                        username = username,
                        email = email,
                        displayName = demo.displayName,
                        bio = demo.bio,
                        firebaseUser = firebaseUser,
                        allowExistingUsername = true
                    )
                } else {
                    markUserOnline(uid)
                }
                Result.success(Unit)
            } catch (signInError: Exception) {
                if (signInError is CancellationException) throw signInError
                val shouldProvisionDemo = signInError is FirebaseAuthInvalidUserException ||
                    signInError is FirebaseAuthInvalidCredentialsException

                if (!shouldProvisionDemo) {
                    return Result.failure(IllegalStateException(mapFriendlyAuthError(signInError)))
                }

                val existingUsernameSnap = db.collection("usernames").document(username).get().await()
                if (existingUsernameSnap.exists()) {
                    return Result.failure(IllegalStateException(mapFriendlyAuthError(signInError)))
                }

                val authResult = auth.createUserWithEmailAndPassword(email, demo.password).await()
                val firebaseUser = authResult.user
                    ?: return Result.failure(IllegalStateException("Demo hesabı oluşturulamadı."))
                val uid = firebaseUser.uid

                try {
                    initializeUserDocuments(
                        uid = uid,
                        username = username,
                        email = email,
                        displayName = demo.displayName,
                        bio = demo.bio,
                        firebaseUser = firebaseUser
                    )
                } catch (txError: Exception) {
                    if (txError is CancellationException) throw txError
                    try {
                        firebaseUser.delete().await()
                    } catch (_: Exception) {
                    }
                    handleFirestoreError(txError, OperationType.WRITE, "users/$uid")
                    return Result.failure(IllegalStateException(mapFriendlyAuthError(txError)))
                }
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFriendlyAuthError(e)))
        }
    }

    private suspend fun initializeUserDocuments(
        uid: String,
        username: String,
        email: String,
        displayName: String,
        bio: String,
        firebaseUser: com.google.firebase.auth.FirebaseUser,
        allowExistingUsername: Boolean = false
    ) {
        firebaseUser.updateProfile(
            userProfileChangeRequest { this.displayName = displayName }
        ).await()

        val displayUsername = cleanUsername(username)
        val usernameKey = normalizeUsername(displayUsername)
        db.runTransaction { tx ->
            val usernameRef = db.collection("usernames").document(usernameKey)
            val existingUsername = tx.get(usernameRef)
            if (existingUsername.exists() && (!allowExistingUsername || existingUsername.getString("uid") != uid)) {
                throw IllegalStateException("USERNAME_TAKEN")
            }
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            val settingsRef = userRef.collection("settings").document("preferences")

            if (!existingUsername.exists()) {
                tx.set(
                    usernameRef,
                    mapOf(
                        "uid" to uid,
                        "username" to usernameKey,
                        "email" to email,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            tx.set(
                userRef,
                mapOf(
                    "uid" to uid,
                    "username" to displayUsername,
                    "email" to email,
                    "displayName" to displayName,
                    "bio" to bio,
                    "photoUrl" to "",
                    "coverUrl" to "",
                    "birthDate" to "",
                    "city" to "",
                    "website" to "",
                    "privateAccount" to false,
                    "allowMessageWithoutFollow" to true,
                    "onlineNow" to true,
                    "lastSeen" to FieldValue.serverTimestamp(),
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "accountFrozen" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                publicRef,
                mapOf(
                    "uid" to uid,
                    "username" to displayUsername,
                    "usernameLower" to usernameKey,
                    "displayName" to displayName,
                    "bio" to bio,
                    "photoUrl" to "",
                    "coverUrl" to "",
                    "city" to "",
                    "website" to "",
                    "privateAccount" to false,
                    "allowMessageWithoutFollow" to true,
                    "whoCanMessage" to WhoCanMessage.EVERYONE.name,
                    "onlineNow" to true,
                    "lastSeen" to FieldValue.serverTimestamp(),
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "accountFrozen" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                settingsRef,
                mapOf(
                    "uid" to uid,
                    "whoCanMessage" to WhoCanMessage.EVERYONE.name,
                    "lastSeenVisible" to true,
                    "onlineStatusVisible" to true,
                    "readReceiptsEnabled" to true,
                    "statusPrivacyDefault" to StatusPrivacy.PUBLIC.name,
                    "msgNotifications" to true,
                    "groupNotifications" to true,
                    "followRequestNotifications" to true,
                    "newFollowerNotifications" to true,
                    "statusNotifications" to true,
                    "likeCommentNotifications" to true,
                    "soundEnabled" to true,
                    "vibrateEnabled" to true,
                    "themeMode" to ThemeMode.SYSTEM.name,
                    "chatWallpaper" to "DEFAULT",
                    "fontScale" to FontScaleOption.MEDIUM.name,
                    "enterToSend" to false,
                    "autoDownloadMedia" to true,
                    "chatBackupEnabled" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }

    private suspend fun markUserOnline(uid: String) {
        val updateMap = mapOf(
            "onlineNow" to true,
            "accountFrozen" to false,
            "lastSeen" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                val storedUsername = userSnap.getString("username").orEmpty()
                val storedEmail = userSnap.getString("email").orEmpty().ifBlank { auth.currentUser?.email.orEmpty() }
                val key = normalizeUsername(storedUsername)
                if (key.isNotBlank() && isValidUsernameFormat(key) && storedEmail.isNotBlank()) {
                    val usernameRef = db.collection("usernames").document(key)
                    if (!usernameRef.get().await().exists()) {
                        usernameRef.set(
                            mapOf(
                                "uid" to uid,
                                "username" to key,
                                "email" to storedEmail,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                userRef.update(updateMap).await()
                runCatching { db.collection("public_profiles").document(uid).update(updateMap).await() }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        }
    }

    suspend fun restoreReopenedProfileIfNeeded(): Result<Unit> {
        val firebaseUser = auth.currentUser ?: return Result.success(Unit)
        val uid = firebaseUser.uid
        return try {
            val userSnap = db.collection("users").document(uid).get().await()
            if (userSnap.exists()) {
                return Result.success(Unit)
            }
            val email = firebaseUser.email.orEmpty().ifBlank { "$uid@imachat.app" }
            val displayName = firebaseUser.displayName
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@").trim().ifBlank { "İmaChat Üyesi" }
                    .take(60)
            val baseRaw = email.substringBefore("@")
                .ifBlank { displayName }
                .lowercase(Locale.ROOT)
                .replace("\u0307", "")
                .filter { it.isLetterOrDigit() || it == '_' || it == '.' }
                .ifBlank { "kullanici" }
                .take(22)
            val paddedBase = if (baseRaw.length < 3) "${baseRaw}_user" else baseRaw
            var candidate = paddedBase
            var suffix = 1
            while (suffix <= 5) {
                val snap = db.collection("usernames").document(candidate).get().await()
                if (!snap.exists() || snap.getString("uid") == uid) break
                candidate = "${paddedBase.take(20)}_${uid.take(4)}$suffix"
                suffix++
            }
            if (db.collection("usernames").document(candidate).get().await().let {
                    it.exists() && it.getString("uid") != uid
                }
            ) {
                candidate = "u_${uid.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }.take(18)}"
            }
            initializeUserDocuments(
                uid = uid,
                username = candidate,
                email = email,
                displayName = displayName,
                bio = "",
                firebaseUser = firebaseUser,
                allowExistingUsername = true
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun loginWithEmailOrUsername(
        identifier: String,
        password: String
    ): Result<Unit> {
        val trimmed = identifier.trim()
        if (trimmed.isEmpty() || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Lütfen e-posta/kullanıcı adı ve şifrenizi girin."))
        }
        return try {
            val isEmailAttempt = !trimmed.startsWith("@") && trimmed.contains("@")
            val resolvedEmail = if (isEmailAttempt) {
                if (!isValidEmailFormat(trimmed)) {
                    return Result.failure(IllegalArgumentException("Lütfen geçerli bir e-posta adresi girin."))
                }
                trimmed
            } else {
                val usernameInput = cleanUsername(trimmed)
                val normalizedInput = normalizeUsername(usernameInput)
                if (!isValidUsernameFormat(usernameInput)) {
                    return Result.failure(IllegalArgumentException("Geçersiz kullanıcı adı formatı."))
                }
                val fromIndex = resolveEmailForUsername(usernameInput)
                if (fromIndex != null) {
                    fromIndex
                } else {
                    val matchingDemo = DemoAccountCatalog.accounts.firstOrNull {
                        normalizeUsername(it.username) == normalizedInput
                    }
                    if (matchingDemo != null) {
                        if (password == matchingDemo.password) {
                            return loginWithDemoAccount(matchingDemo)
                        }
                        matchingDemo.email
                    } else {
                        return Result.failure(IllegalArgumentException("Bu kullanıcı adına ait bir hesap bulunamadı."))
                    }
                }
            }

            val result = auth.signInWithEmailAndPassword(resolvedEmail, password).await()
            val uid = result.user?.uid
            if (uid != null) {
                markUserOnline(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFriendlyAuthError(e)))
        }
    }

    suspend fun sendPasswordReset(identifier: String): Result<Unit> {
        val trimmed = identifier.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Lütfen e-posta adresinizi veya kullanıcı adınızı girin."))
        }
        return try {
            val isEmailAttempt = !trimmed.startsWith("@") && trimmed.contains("@")
            val email = if (isEmailAttempt) {
                if (!isValidEmailFormat(trimmed)) {
                    return Result.failure(IllegalArgumentException("Geçerli bir e-posta adresi girin."))
                }
                trimmed
            } else {
                val usernameInput = cleanUsername(trimmed)
                resolveEmailForUsername(usernameInput)
                    ?: return Result.failure(IllegalArgumentException("Bu kullanıcı adıyla eşleşen hesap bulunamadı."))
            }
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFriendlyAuthError(e)))
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        if (!isStrongPassword(newPassword)) {
            return Result.failure(IllegalArgumentException("Yeni şifre en az 8 karakter olmalı, harf ve rakam içermelidir."))
        }
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Oturum bulunamadı."))
        val email = user.email ?: return Result.failure(IllegalStateException("E-posta bilgisi bulunamadı."))
        return try {
            user.reauthenticate(EmailAuthProvider.getCredential(email, currentPassword)).await()
            user.updatePassword(newPassword).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFriendlyAuthError(e)))
        }
    }

    suspend fun requestEmailChange(currentPassword: String, newEmail: String): Result<Unit> {
        val trimmed = newEmail.trim()
        if (!isValidEmailFormat(trimmed)) {
            return Result.failure(IllegalArgumentException("Lütfen geçerli bir yeni e-posta adresi girin."))
        }
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Oturum bulunamadı."))
        val oldEmail = user.email ?: return Result.failure(IllegalStateException("Mevcut e-posta bulunamadı."))
        return try {
            user.reauthenticate(EmailAuthProvider.getCredential(oldEmail, currentPassword)).await()
            user.verifyBeforeUpdateEmail(trimmed).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFriendlyAuthError(e)))
        }
    }

    suspend fun sendEmailVerification(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Oturum bulunamadı."))
        return try {
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFriendlyAuthError(e)))
        }
    }

    suspend fun changeUsername(oldUsernameRaw: String, newUsernameRaw: String): Result<String> {
        val oldDisplay = cleanUsername(oldUsernameRaw)
        val oldKey = normalizeUsername(oldDisplay)
        val newDisplay = cleanUsername(newUsernameRaw)
        val newKey = normalizeUsername(newDisplay)
        if (!isValidUsernameFormat(newDisplay)) {
            return Result.failure(IllegalArgumentException("Kullanıcı adı 3-30 karakter; harfler, rakam, '_' ve '.' olabilir."))
        }
        if (oldDisplay == newDisplay) {
            return Result.failure(IllegalArgumentException("Yeni kullanıcı adı mevcut kullanıcı adıyla aynı."))
        }
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Oturum bulunamadı."))
        val uid = user.uid
        val email = user.email ?: ""

        return try {
            db.runTransaction { tx ->
                if (oldKey != newKey) {
                    val newRef = db.collection("usernames").document(newKey)
                    if (tx.get(newRef).exists()) {
                        throw IllegalStateException("USERNAME_TAKEN")
                    }
                    val oldRef = db.collection("usernames").document(oldKey)
                    tx.set(
                        newRef,
                        mapOf(
                            "uid" to uid,
                            "username" to newKey,
                            "email" to email,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (oldKey.isNotBlank() && tx.get(oldRef).exists()) {
                        tx.delete(oldRef)
                    }
                }
                tx.update(
                    db.collection("users").document(uid),
                    mapOf("username" to newDisplay, "updatedAt" to FieldValue.serverTimestamp())
                )
                tx.update(
                    db.collection("public_profiles").document(uid),
                    mapOf(
                        "username" to newDisplay,
                        "usernameLower" to newKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(newDisplay)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.message?.contains("USERNAME_TAKEN") == true) {
                Result.failure(IllegalStateException("Bu kullanıcı adı zaten kullanımda."))
            } else {
                handleFirestoreError(e, OperationType.WRITE, "usernames/$newKey")
                Result.failure(IllegalStateException("Kullanıcı adı güncellenemedi."))
            }
        }
    }

    suspend fun freezeAccount(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum bulunamadı."))
        return try {
            withContext(NonCancellable) {
                val updates = mapOf(
                    "accountFrozen" to true,
                    "onlineNow" to false,
                    "lastSeen" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("users").document(uid).update(updates).await()
                db.collection("public_profiles").document(uid).update(updates).await()
                auth.signOut()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(IllegalStateException("Hesap dondurulurken hata oluştu."))
        }
    }

    suspend fun deleteAccountPermanently(currentPassword: String, username: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Oturum bulunamadı."))
        val uid = user.uid
        val email = user.email ?: return Result.failure(IllegalStateException("E-posta bulunamadı."))
        return try {
            user.reauthenticate(EmailAuthProvider.getCredential(email, currentPassword)).await()
            withContext(NonCancellable) {
                val normUsername = normalizeUsername(username)
                if (normUsername.isNotBlank()) {
                    try {
                        db.collection("usernames").document(normUsername).delete().await()
                    } catch (_: Exception) {
                    }
                }
                try {
                    db.collection("users").document(uid).collection("settings").document("preferences").delete().await()
                } catch (_: Exception) {
                }
                try {
                    db.collection("public_profiles").document(uid).delete().await()
                } catch (_: Exception) {
                }
                try {
                    db.collection("users").document(uid).delete().await()
                } catch (_: Exception) {
                }
                user.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFriendlyAuthError(e)))
        }
    }

    suspend fun signOutSafely() {
        withContext(NonCancellable) {
            val uid = auth.currentUser?.uid
            if (uid != null) {
                try {
                    val offlineMap = mapOf(
                        "onlineNow" to false,
                        "lastSeen" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    db.collection("users").document(uid).update(offlineMap).await()
                    db.collection("public_profiles").document(uid).update(offlineMap).await()
                } catch (_: Exception) {
                }
            }
            auth.signOut()
        }
    }

    private fun mapFriendlyAuthError(e: Exception): String {
        return when (e) {
            is FirebaseAuthWeakPasswordException ->
                "Şifreniz yeterince güçlü değil. En az 8 karakter, harf ve rakam kullanın."
            is FirebaseAuthUserCollisionException ->
                "Bu e-posta adresi zaten başka bir hesaba kayıtlı."
            is FirebaseAuthInvalidCredentialsException ->
                "E-posta/kullanıcı adı veya şifre hatalı."
            is FirebaseAuthInvalidUserException ->
                "Bu bilgilere sahip bir kullanıcı hesabı bulunamadı."
            is FirebaseAuthException -> when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "E-posta/Şifre ile giriş henüz Firebase Console üzerinden etkinleştirilmemiş."
                "ERROR_TOO_MANY_REQUESTS" ->
                    "Çok fazla deneme yaptınız. Lütfen biraz bekleyip tekrar deneyin."
                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "Ağ bağlantısı hatası. İnternet bağlantınızı kontrol edin."
                else -> "Kimlik doğrulama işlemi tamamlanamadı. Lütfen bilgilerinizi kontrol edin."
            }
            is FirebaseException -> e.localizedMessage ?: "Bağlantı sırasında bir hata oluştu."
            else -> e.message ?: "İşlem sırasında beklenmeyen bir hata oluştu."
        }
    }
}
