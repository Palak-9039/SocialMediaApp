package com.example.finalproject.data.repository

import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.finalproject.Util.NotificationHelper
import com.example.finalproject.Util.Resource
import com.example.finalproject.Util.SharedPrefsManager
import com.example.finalproject.di.ThreadsReference
import com.example.finalproject.domain.Repository.MediaRepository
import com.example.finalproject.domain.Repository.PostRepository
import com.example.finalproject.domain.Repository.UserRepository
import com.example.finalproject.domain.model.PostData
import com.example.finalproject.domain.model.User
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * Implementation of [PostRepository] that handles post-related data operations
 * using Firebase Realtime Database and a [MediaRepository] for image uploads.
 *
 * @property mediaRepository Repository used for uploading images to Cloudinary.
 * @property threadRef Firebase Database reference pointing to the "threads" node.
 * @property userRepository Repository for accessing user follower data.
 * @property sharedPrefs Manager for local storage of notification timestamps.
 * @property notificationHelper Helper for triggering push notifications.
 */
class PostRepositoryImpl @Inject constructor(
    private val mediaRepository: MediaRepository,
    @ThreadsReference private val threadRef: DatabaseReference,
    private val userRepository: UserRepository,
    private val sharedPrefs: SharedPrefsManager,
    private val notificationHelper: NotificationHelper
) : PostRepository {


    /**
     * Saves a new thread to the database.
     */
    @RequiresApi(Build.VERSION_CODES.O)
    override fun saveThread(
        uid: String,
        imageUrl: Uri?,
        caption: String
    ): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading())

        try {
            var finalImageUrl = ""

            if (imageUrl != null) {
                val uploadResult = mediaRepository.uploadImage(imageUrl)
                if (uploadResult is Resource.Success) {
                    finalImageUrl = uploadResult.data ?: ""
                } else {
                    emit(Resource.Error(uploadResult.message ?: "Image upload failed"))
                    return@flow
                }
            }

            val currentDateTime = LocalDateTime.now(ZoneOffset.UTC)
            val threadTimestamp = currentDateTime.format(DateTimeFormatter.ISO_DATE_TIME)
            val threadId = threadRef.push().key ?: throw Exception("Push key is null")

            val threadObject = PostData(
                uid = uid,
                imageUrl = finalImageUrl,
                caption = caption,
                timestamp = threadTimestamp,
                likes = emptyMap(),
                threadId = threadId,
                comments = emptyMap()
            )

            threadRef.child(threadId).setValue(threadObject).await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Failed to save the thread"))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Fetches all threads created by a specific user.
     */
    override fun fetchThreads(uid: String): Flow<Resource<List<PostData>>> = flow {
        emit(Resource.Loading())
        try {
            val snapshot = threadRef.orderByChild("uid").equalTo(uid).get().await()
            val resultList = snapshot.children.reversed().mapNotNull {
                it.getValue(PostData::class.java)
            }
            emit(Resource.Success(resultList))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Could not fetch the threads"))
        }
    }.flowOn(Dispatchers.IO)


    /**
     * Retrieves data for a single thread by its ID.
     */
    override fun getThreadData(threadId: String): Flow<Resource<PostData>> = flow {
        emit(Resource.Loading())
        try {
            val snapshot = threadRef.child(threadId).get().await()
            val threadData = snapshot.getValue(PostData::class.java)

            if (threadData != null) {
                emit(Resource.Success(threadData))
            } else {
                emit(Resource.Error("Thread not found"))
            }
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "An unexpected error occurred"))
        }
    }

    /**
     * Observes the database for any new threads being added in real-time.
     */
    override fun observeNewThreads(): Flow<PostData> = callbackFlow {
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                snapshot.getValue(PostData::class.java)?.let { trySend(it) }
            }
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onChildRemoved(snapshot: DataSnapshot) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) { close() }
        }
        threadRef.addChildEventListener(listener)
        awaitClose { threadRef.removeEventListener(listener) }
    }

    /**
     * Orchestrates the notification service for new threads.
     * This logic is now decoupled from the ViewModel for better architecture.
     */
    override suspend fun startNewThreadNotificationService() {
        observeNewThreads().collect { thread ->
            val lastNotifiedTimestamp = sharedPrefs.getLastNotifiedTimestamp()
            val threadId = thread.threadId ?: return@collect
            val userId = thread.uid ?: return@collect

            // Avoid re-notifying for old threads
            if (thread.timestamp <= lastNotifiedTimestamp) return@collect

            // Fetch followers and send notifications
            val tokenResult = userRepository.getFollowerOneSignalIds(userId)
            if (tokenResult is Resource.Success) {
                tokenResult.data?.forEach { token ->
                    notificationHelper.sendNotification(
                        title = "New Thread Posted!",
                        message = "Check out the latest thread!",
                        playerId = token
                    )
                }
                sharedPrefs.saveLastNotifiedTimestamp(thread.timestamp)
                sharedPrefs.markNotificationAcknowledged(threadId)
            }
        }
    }

    /**
     * Fetches real-time updates for the main home feed (threads + author details).
     */
    override fun fetchHomeFeed(): Flow<Resource<List<Pair<PostData, User>>>> = callbackFlow {
        trySend(Resource.Loading())

        val userCache = mutableMapOf<String, User>()

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val feedList = mutableListOf<Pair<PostData, User>>()
                        val children = snapshot.children.reversed()
                        for (child in children) {
                            val thread = child.getValue(PostData::class.java)
                            if (thread != null && !thread.uid.isNullOrEmpty()) {
                                val user = userCache.getOrPut(thread.uid) {
                                    when (val res = userRepository.fetchUser(thread.uid)) {
                                        is Resource.Success -> res.data ?: User()
                                        else -> User()
                                    }
                                }
                                feedList.add(Pair(thread, user))
                            }
                        }
                        trySend(Resource.Success(feedList.toList()))
                    } catch (e: Exception) {
                        Log.e("PostRepository", "Error building home feed: ${e.message}")
                        trySend(Resource.Error(e.localizedMessage ?: "Error loading feed"))
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(Resource.Error(error.message))
            }
        }

        val query = threadRef.orderByChild("timestamp")
        query.addValueEventListener(listener)

        awaitClose {
            query.removeEventListener(listener)
        }
    }.flowOn(Dispatchers.IO)
}
