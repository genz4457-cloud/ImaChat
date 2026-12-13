package com.example.features.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.unwrapFirestoreMessage
import com.example.core.model.BlockedUser
import com.example.core.model.FollowRelation
import com.example.core.model.FollowRequest
import com.example.core.model.ProfilePost
import com.example.core.model.PublicProfile
import com.example.core.model.UiState
import com.example.core.model.UserAccount
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: ProfileFollowRepository,
    val currentUserId: String
) : ViewModel() {

    val myAccountState: StateFlow<UiState<UserAccount?>> = repository.observeMyAccount(currentUserId)
        .map<UserAccount?, UiState<UserAccount?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(unwrapFirestoreMessage(error, "Profil yüklenemedi.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myPublicProfile: StateFlow<PublicProfile?> = repository.observePublicProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val directoryProfiles: StateFlow<List<PublicProfile>> = repository.observeActiveProfiles()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myFollowers: StateFlow<List<FollowRelation>> = repository.observeFollowers(currentUserId, false)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myFollowing: StateFlow<List<FollowRelation>> = repository.observeFollowing(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val incomingRequests: StateFlow<List<FollowRequest>> = repository.observeIncomingFollowRequests(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val outgoingRequests: StateFlow<List<FollowRequest>> = repository.observeOutgoingFollowRequests(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blockedUsers: StateFlow<List<BlockedUser>> = repository.observeBlockedUsers(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun clearFeedback() {
        _feedback.value = null
    }

    fun observeOtherFollowers(targetUid: String, targetPrivate: Boolean) =
        repository.observeFollowers(targetUid, targetPrivate)
            .catch { emit(emptyList()) }

    fun observeOtherFollowing(targetUid: String) =
        repository.observeFollowing(targetUid)
            .catch { emit(emptyList()) }

    fun observePostsForUser(targetUid: String, targetPrivate: Boolean, isFollowing: Boolean) =
        repository.observeUserPosts(targetUid, targetPrivate, isFollowing)
            .catch { emit(emptyList()) }

    fun createPost(
        title: String,
        description: String,
        imageUrls: List<String>,
        onDone: () -> Unit
    ) {
        val me = myPublicProfile.value
        if (me == null) {
            _feedback.value = "Profil bilgisi yükleniyor, tekrar deneyin."
            return
        }
        viewModelScope.launch {
            repository.createPost(me, title, description, imageUrls)
                .onSuccess {
                    _feedback.value = "Gönderi paylaşıldı."
                    onDone()
                }
                .onFailure {
                    _feedback.value = unwrapFirestoreMessage(it, "Gönderi paylaşılamadı.")
                }
        }
    }

    fun updatePost(
        postId: String,
        title: String,
        description: String,
        imageUrls: List<String>,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updatePost(postId, title, description, imageUrls)
                .onSuccess {
                    _feedback.value = "Gönderi güncellendi."
                    onDone()
                }
                .onFailure {
                    _feedback.value = unwrapFirestoreMessage(it, "Gönderi güncellenemedi.")
                }
        }
    }

    fun deletePost(postId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess {
                    _feedback.value = "Gönderi silindi."
                    onDone()
                }
                .onFailure {
                    _feedback.value = unwrapFirestoreMessage(it, "Gönderi silinemedi.")
                }
        }
    }

    fun updateProfile(
        displayName: String,
        bio: String,
        website: String,
        city: String,
        birthDate: String,
        privateAccount: Boolean,
        photoUrl: String?,
        coverUrl: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.updateProfileDetails(
                displayName, bio, website, city, birthDate, privateAccount, photoUrl, coverUrl
            )
            res.onSuccess {
                _feedback.value = "Profil güncellendi."
                onDone()
            }.onFailure {
                _feedback.value = it.message ?: "Profil güncellenemedi."
            }
        }
    }

    fun followOrRequest(target: PublicProfile) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            repository.followOrRequestUser(me, target)
                .onSuccess { _feedback.value = it }
                .onFailure { _feedback.value = it.message ?: "İşlem başarısız." }
        }
    }

    fun unfollow(targetUid: String) {
        viewModelScope.launch {
            repository.unfollowUser(targetUid)
                .onSuccess { _feedback.value = "Takip bırakıldı." }
                .onFailure { _feedback.value = "Takip bırakılamadı." }
        }
    }

    fun respondToRequest(request: FollowRequest, accept: Boolean) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            repository.respondToFollowRequest(request, accept, me)
                .onSuccess { _feedback.value = if (accept) "İstek kabul edildi." else "İstek reddedildi." }
                .onFailure { _feedback.value = "İstek yanıtlanamadı." }
        }
    }

    fun blockUser(target: PublicProfile) {
        viewModelScope.launch {
            repository.blockUser(target)
                .onSuccess { _feedback.value = "${target.displayName} engellendi." }
                .onFailure { _feedback.value = "Kullanıcı engellenemedi." }
        }
    }

    fun unblockUser(blockedUid: String) {
        viewModelScope.launch {
            repository.unblockUser(blockedUid)
                .onSuccess { _feedback.value = "Engel kaldırıldı." }
        }
    }

    fun report(targetId: String, targetType: String, reason: String, details: String) {
        viewModelScope.launch {
            repository.submitReport(targetId, targetType, reason, details)
                .onSuccess { _feedback.value = "Bildiriminiz alındı." }
                .onFailure { _feedback.value = "Bildirim gönderilemedi." }
        }
    }
}
