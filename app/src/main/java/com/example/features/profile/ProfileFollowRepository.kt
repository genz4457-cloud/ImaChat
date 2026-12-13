package com.example.features.profile

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.core.model.BlockedUser
import com.example.core.model.FollowRelation
import com.example.core.model.FollowRequest
import com.example.core.model.FollowRequestStatus
import com.example.core.model.NotificationType
import com.example.core.model.ProfilePost
import com.example.core.model.PublicProfile
import com.example.core.model.UserAccount
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ProfileFollowRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Oturum açık değil.")

    fun observeMyAccount(uid: String): Flow<UserAccount?> {
        return db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    }

    fun observePublicProfile(uid: String): Flow<PublicProfile?> {
        return db.collection("public_profiles").document(uid)
            .snapshots()
            .map { it.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    }

    fun observeActiveProfiles(): Flow<List<PublicProfile>> {
        return db.collection("public_profiles")
            .whereEqualTo("accountFrozen", false)
            .snapshots()
            .map { snap ->
                snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.usernameLower }
            }
    }

    fun observeFollowers(targetUid: String, targetIsPrivate: Boolean): Flow<List<FollowRelation>> {
        val currentUid = auth.currentUser?.uid ?: ""
        val base = db.collection("follows").whereEqualTo("targetUid", targetUid)
        val query = if (targetUid == currentUid || !targetIsPrivate) {
            if (targetUid == currentUid) base else base.whereEqualTo("targetPrivate", false)
        } else {
            base.whereEqualTo("followerUid", currentUid)
        }
        return query.snapshots().map { snap ->
            snap.toObjects(FollowRelation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeFollowing(followerUid: String): Flow<List<FollowRelation>> {
        val currentUid = auth.currentUser?.uid ?: ""
        val base = db.collection("follows").whereEqualTo("followerUid", followerUid)
        val query = if (followerUid == currentUid) base else base.whereEqualTo("targetPrivate", false)
        return query.snapshots().map { snap ->
            snap.toObjects(FollowRelation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeIncomingFollowRequests(uid: String): Flow<List<FollowRequest>> {
        return db.collection("follow_requests")
            .whereEqualTo("toUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FollowRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status == FollowRequestStatus.PENDING.name }
            }
    }

    fun observeOutgoingFollowRequests(uid: String): Flow<List<FollowRequest>> {
        return db.collection("follow_requests")
            .whereEqualTo("fromUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FollowRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status == FollowRequestStatus.PENDING.name }
            }
    }

    fun observeBlockedUsers(uid: String): Flow<List<BlockedUser>> {
        return db.collection("users").document(uid).collection("blocked_users")
            .snapshots()
            .map { snap ->
                snap.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
    }

    fun observeUserPosts(
        targetUid: String,
        targetIsPrivate: Boolean,
        isFollowing: Boolean
    ): Flow<List<ProfilePost>> {
        val currentUid = auth.currentUser?.uid ?: return flowOf(emptyList())
        if (targetUid != currentUid && targetIsPrivate && !isFollowing) {
            return flowOf(emptyList())
        }
        val base = db.collection("posts").whereEqualTo("authorUid", targetUid)
        val query = when {
            targetUid == currentUid -> base
            !targetIsPrivate -> base.whereEqualTo("visibilityPublic", true)
            else -> base.whereArrayContains("audienceUids", currentUid)
        }
        return query.snapshots().map { snap ->
            snap.toObjects(ProfilePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
        }
    }

    suspend fun createPost(
        author: PublicProfile,
        title: String,
        description: String,
        imageUrls: List<String>
    ): Result<String> {
        val uid = requireUid()
        val cleanImages = imageUrls.filter { it.isNotBlank() }.take(6)
        if (cleanImages.isEmpty()) {
            return Result.failure(IllegalArgumentException("En az 1 fotoğraf seçmelisiniz."))
        }
        val docRef = db.collection("posts").document()
        return try {
            val followerUids = db.collection("follows")
                .whereEqualTo("targetUid", uid)
                .get()
                .await()
                .documents
                .mapNotNull { it.getString("followerUid") }
            val audience = (listOf(uid) + followerUids).distinct().take(200)
            val payload = mapOf(
                "authorUid" to uid,
                "authorUsername" to author.username.ifBlank { "kullanici" },
                "authorDisplayName" to author.displayName.ifBlank { author.username.ifBlank { "Kullanıcı" } },
                "authorPhotoUrl" to author.photoUrl,
                "title" to title.trim().take(140),
                "description" to description.trim().take(1000),
                "imageUrls" to cleanImages,
                "visibilityPublic" to !author.privateAccount,
                "audienceUids" to audience,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updatePost(
        postId: String,
        title: String,
        description: String,
        imageUrls: List<String>
    ): Result<Unit> {
        val cleanImages = imageUrls.filter { it.isNotBlank() }.take(6)
        if (cleanImages.isEmpty()) {
            return Result.failure(IllegalArgumentException("Gönderide en az 1 fotoğraf bulunmalıdır."))
        }
        val path = "posts/$postId"
        return try {
            requireUid()
            db.document(path).update(
                mapOf(
                    "title" to title.trim().take(140),
                    "description" to description.trim().take(1000),
                    "imageUrls" to cleanImages,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUid()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(
        displayName: String,
        bio: String,
        website: String,
        city: String,
        birthDate: String,
        privateAccount: Boolean,
        photoUrl: String?,
        coverUrl: String?
    ): Result<Unit> {
        val uid = requireUid()
        val cleanName = displayName.trim().ifEmpty { return Result.failure(IllegalArgumentException("Görünen isim boş olamaz.")) }
        val userPath = "users/$uid"
        return try {
            val userUpdates = mutableMapOf<String, Any?>(
                "displayName" to cleanName.take(60),
                "bio" to bio.trim().take(300),
                "website" to website.trim().take(200),
                "city" to city.trim().take(80),
                "birthDate" to birthDate.trim().take(32),
                "privateAccount" to privateAccount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoUrl != null) userUpdates["photoUrl"] = photoUrl
            if (coverUrl != null) userUpdates["coverUrl"] = coverUrl

            val publicUpdates = mutableMapOf<String, Any?>(
                "displayName" to cleanName.take(60),
                "bio" to bio.trim().take(300),
                "website" to website.trim().take(200),
                "city" to city.trim().take(80),
                "privateAccount" to privateAccount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoUrl != null) publicUpdates["photoUrl"] = photoUrl
            if (coverUrl != null) publicUpdates["coverUrl"] = coverUrl

            val batch = db.batch()
            batch.update(db.collection("users").document(uid), userUpdates.filterValues { it != null } as Map<String, Any>)
            batch.update(db.collection("public_profiles").document(uid), publicUpdates.filterValues { it != null } as Map<String, Any>)

            val myPostsSnap = db.collection("posts").whereEqualTo("authorUid", uid).get().await()
            if (!myPostsSnap.isEmpty) {
                val followerUids = db.collection("follows")
                    .whereEqualTo("targetUid", uid)
                    .get()
                    .await()
                    .documents
                    .mapNotNull { it.getString("followerUid") }
                val syncedAudience = (listOf(uid) + followerUids).distinct().take(200)
                myPostsSnap.documents.forEach { postDoc ->
                    val postUpdates = mutableMapOf<String, Any>(
                        "authorDisplayName" to cleanName.take(60),
                        "visibilityPublic" to !privateAccount,
                        "audienceUids" to syncedAudience,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (photoUrl != null) postUpdates["authorPhotoUrl"] = photoUrl
                    batch.update(postDoc.reference, postUpdates)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun followOrRequestUser(me: PublicProfile, target: PublicProfile): Result<String> {
        val uid = requireUid()
        if (uid == target.uid) return Result.failure(IllegalArgumentException("Kendinizi takip edemezsiniz."))
        return try {
            val followId = "${uid}_${target.uid}"
            val reqId = "${uid}_${target.uid}"
            if (target.privateAccount) {
                val reqRef = db.collection("follow_requests").document(reqId)
                val existing = reqRef.get().await()
                if (existing.exists() && existing.getString("status") == FollowRequestStatus.PENDING.name) {
                    reqRef.delete().await()
                    return Result.success("Takip isteği iptal edildi.")
                }
                val batch = db.batch()
                batch.set(
                    reqRef,
                    mapOf(
                        "fromUid" to uid,
                        "toUid" to target.uid,
                        "fromUsername" to me.username,
                        "fromDisplayName" to me.displayName,
                        "fromPhotoUrl" to me.photoUrl,
                        "toUsername" to target.username,
                        "toDisplayName" to target.displayName,
                        "status" to FollowRequestStatus.PENDING.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "recipientUid" to target.uid,
                        "actorUid" to uid,
                        "actorUsername" to me.username,
                        "actorDisplayName" to me.displayName,
                        "actorPhotoUrl" to me.photoUrl,
                        "type" to NotificationType.FOLLOW_REQUEST.name,
                        "title" to "Yeni takip isteği",
                        "body" to "@${me.username} seni takip etmek istiyor",
                        "targetId" to uid,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success("Takip isteği gönderildi.")
            } else {
                val followRef = db.collection("follows").document(followId)
                val batch = db.batch()
                batch.set(
                    followRef,
                    mapOf(
                        "followerUid" to uid,
                        "targetUid" to target.uid,
                        "followerUsername" to me.username,
                        "followerDisplayName" to me.displayName,
                        "followerPhotoUrl" to me.photoUrl,
                        "targetUsername" to target.username,
                        "targetDisplayName" to target.displayName,
                        "targetPhotoUrl" to target.photoUrl,
                        "targetPrivate" to target.privateAccount,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("public_profiles").document(target.uid),
                    mapOf(
                        "followersCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("public_profiles").document(uid),
                    mapOf(
                        "followingCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "followingCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "recipientUid" to target.uid,
                        "actorUid" to uid,
                        "actorUsername" to me.username,
                        "actorDisplayName" to me.displayName,
                        "actorPhotoUrl" to me.photoUrl,
                        "type" to NotificationType.NEW_FOLLOWER.name,
                        "title" to "Yeni takipçi",
                        "body" to "@${me.username} seni takip etmeye başladı",
                        "targetId" to uid,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success("Takip ediliyor.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "follows/${uid}_${target.uid}")
            Result.failure(e)
        }
    }

    suspend fun unfollowUser(targetUid: String): Result<Unit> {
        val uid = requireUid()
        val followId = "${uid}_$targetUid"
        return try {
            val batch = db.batch()
            batch.delete(db.collection("follows").document(followId))
            batch.update(
                db.collection("public_profiles").document(targetUid),
                mapOf(
                    "followersCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf(
                    "followingCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "followingCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val sharedPosts = db.collection("posts")
                .whereEqualTo("authorUid", targetUid)
                .whereArrayContains("audienceUids", uid)
                .get()
                .await()
            sharedPosts.documents.forEach { postDoc ->
                batch.update(
                    postDoc.reference,
                    mapOf(
                        "audienceUids" to FieldValue.arrayRemove(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "follows/$followId")
            Result.failure(e)
        }
    }

    suspend fun respondToFollowRequest(request: FollowRequest, accept: Boolean, me: PublicProfile): Result<Unit> {
        val uid = requireUid()
        val reqRef = db.collection("follow_requests").document(request.id.ifBlank { "${request.fromUid}_${request.toUid}" })
        return try {
            val batch = db.batch()
            if (accept) {
                batch.update(
                    reqRef,
                    mapOf(
                        "status" to FollowRequestStatus.ACCEPTED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("follows").document("${request.fromUid}_$uid"),
                    mapOf(
                        "followerUid" to request.fromUid,
                        "targetUid" to uid,
                        "followerUsername" to request.fromUsername,
                        "followerDisplayName" to request.fromDisplayName,
                        "followerPhotoUrl" to request.fromPhotoUrl,
                        "targetUsername" to me.username,
                        "targetDisplayName" to me.displayName,
                        "targetPhotoUrl" to me.photoUrl,
                        "targetPrivate" to me.privateAccount,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("public_profiles").document(uid),
                    mapOf(
                        "followersCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "followersCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("public_profiles").document(request.fromUid),
                    mapOf(
                        "followingCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val myPostsSnap = db.collection("posts").whereEqualTo("authorUid", uid).get().await()
                myPostsSnap.documents.forEach { postDoc ->
                    batch.update(
                        postDoc.reference,
                        mapOf(
                            "audienceUids" to FieldValue.arrayUnion(request.fromUid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                batch.update(
                    reqRef,
                    mapOf(
                        "status" to FollowRequestStatus.REJECTED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reqRef.path)
            Result.failure(e)
        }
    }

    suspend fun blockUser(target: PublicProfile): Result<Unit> {
        val uid = requireUid()
        val path = "users/$uid/blocked_users/${target.uid}"
        return try {
            db.document(path).set(
                mapOf(
                    "blockedUid" to target.uid,
                    "blockedUsername" to target.username,
                    "blockedDisplayName" to target.displayName.ifBlank { target.username },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        val uid = requireUid()
        val path = "users/$uid/blocked_users/$blockedUid"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(targetId: String, targetType: String, reason: String, details: String): Result<Unit> {
        val uid = requireUid()
        val docRef = db.collection("reports").document()
        return try {
            docRef.set(
                mapOf(
                    "reporterUid" to uid,
                    "targetId" to targetId,
                    "targetType" to targetType,
                    "reason" to reason.trim().ifEmpty { "Genel Bildirim" }.take(120),
                    "details" to details.trim().take(1000),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}
