package com.example.finalproject.data.repository

import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.Repository.userReposotoryy
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val firestore: FirebaseFirestore
) : userReposotoryy{
    override suspend fun getFollowerOneSignalIds(userId: String): Resource<List<String>> {
        return try {
            // 1. Get Followers from Firestore
            val followersDoc = firestore.collection("Followers").document(userId).get().await()
            val followerIds = followersDoc.get("followers_id") as? List<String> ?: emptyList()

            // 2. Map IDs to OneSignal Tokens from Realtime DB
            val tokens = followerIds.mapNotNull { followerId ->
                database.getReference("users").child(followerId).child("oneSignalId").get().await().getValue(String::class.java)
            }
            Resource.Success(tokens)
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Failed to fetch tokens")
        }
    }
}