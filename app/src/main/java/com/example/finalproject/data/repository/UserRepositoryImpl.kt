package com.example.finalproject.data.repository

import android.util.Log
import com.example.finalproject.Util.NotificationHelper
import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.Repository.UserRepository
import com.example.finalproject.domain.model.User
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val firestore: FirebaseFirestore,
    private val notificationHelper: NotificationHelper
) : UserRepository {

    private val userRef = database.getReference("users")

    override suspend fun getFollowerOneSignalIds(userId: String): Resource<List<String>> {
        return try {
            val followersDoc = firestore.collection("Followers").document(userId).get().await()
            val followerIds = followersDoc.get("followers_id") as? List<String> ?: emptyList()

            val tokens = followerIds.mapNotNull { followerId ->
                userRef.child(followerId).child("oneSignalId").get().await()
                    .getValue(String::class.java)
            }
            Resource.Success(tokens)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to fetch tokens")
        }
    }

    override fun listenToUser(userId: String): Flow<Resource<User>> = callbackFlow {
        trySend(Resource.Loading())
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                snapshot.getValue(User::class.java)?.let {
                    trySend(Resource.Success(it))
                }
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(Resource.Error(error.message))
            }
        }
        userRef.child(userId).addValueEventListener(listener)
        awaitClose { userRef.child(userId).removeEventListener(listener) }
    }

    override suspend fun fetchUser(userId: String): Resource<User> {
        return try {
            val snapshot = userRef.child(userId).get().await()
            val user = snapshot.getValue(User::class.java)
            if (user != null) Resource.Success(user) else Resource.Error("User not found")
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to fetch user")
        }
    }

    override suspend fun followUser(targetUserId: String, currentUserId: String): Resource<Unit> {
        return try {
            val followerRef = firestore.collection("Followers").document(targetUserId)
            val followingRef = firestore.collection("Followings").document(currentUserId)

            // Ensure documents exist
            if (!followerRef.get().await().exists()) {
                followerRef.set(mapOf("followers_id" to listOf<String>())).await()
            }
            if (!followingRef.get().await().exists()) {
                followingRef.set(mapOf("following_id" to listOf<String>())).await()
            }

            // Update lists
            followerRef.update("followers_id", FieldValue.arrayUnion(currentUserId)).await()
            followingRef.update("following_id", FieldValue.arrayUnion(targetUserId)).await()

            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to follow user")
        }
    }

    override fun getFollowers(userId: String): Flow<Resource<List<String>>> = callbackFlow {
        trySend(Resource.Loading())
        val docRef = firestore.collection("Followers").document(userId)
        val registration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Resource.Error(error.message ?: "Error fetching followers"))
                return@addSnapshotListener
            }
            val list = snapshot?.get("followers_id") as? List<String> ?: emptyList()
            trySend(Resource.Success(list))
        }
        awaitClose { registration.remove() }
    }

    override fun getFollowing(userId: String): Flow<Resource<List<String>>> = callbackFlow {
        trySend(Resource.Loading())
        val docRef = firestore.collection("Followings").document(userId)
        val registration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Resource.Error(error.message ?: "Error fetching following"))
                return@addSnapshotListener
            }
            val list = snapshot?.get("following_id") as? List<String> ?: emptyList()
            trySend(Resource.Success(list))
        }
        awaitClose { registration.remove() }
    }

    override suspend fun startNewFollowerNotificationService(userId: String) {
        val docRef = firestore.collection("Followers").document(userId)
        var isInitialSnapshot = true

        callbackFlow<List<String>> {
            val registration = docRef.addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null && snapshot.exists()) {
                    val followers = snapshot.get("followers_id") as? List<String> ?: emptyList()
                    trySend(followers)
                }
            }
            awaitClose { registration.remove() }
        }.collect { followers ->
            if (isInitialSnapshot) {
                isInitialSnapshot = false
                return@collect
            }

            val latestFollowerId = followers.lastOrNull() ?: return@collect

            try {
                // Get follower's name
                val followerSnapshot = userRef.child(latestFollowerId).get().await()
                val followerName = followerSnapshot.child("userName").getValue(String::class.java) ?: "Someone"

                // Get target user's OneSignal ID
                val targetUserSnapshot = userRef.child(userId).get().await()
                val oneSignalId = targetUserSnapshot.child("oneSignalId").getValue(String::class.java)

                if (!oneSignalId.isNullOrEmpty()) {
                    notificationHelper.sendNotification(
                        "New Follower!",
                        "@$followerName started following you!",
                        oneSignalId
                    )
                }
            } catch (e: Exception) {
                Log.e("UserRepository", "Error in follower notification service: ${e.message}")
            }
        }
    }

    override fun fetchAllUsers(): Flow<Resource<List<User>>> = callbackFlow{
        trySend(Resource.Loading())

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val userList = snapshot.children.mapNotNull { it.getValue(User::class.java) }

                trySend(Resource.Success(userList))

        }

            override fun onCancelled(error : DatabaseError) {
                trySend(Resource.Error(error.message))
            }
        }
            userRef.addValueEventListener(listener)
            awaitClose {
                userRef.removeEventListener(listener)
            }
        }
}
