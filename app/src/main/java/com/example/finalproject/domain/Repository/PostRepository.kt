package com.example.finalproject.domain.Repository

import android.net.Uri
import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.model.PostData
import com.example.finalproject.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for handling thread/post data operations.
 */
interface PostRepository {
    /**
     * Saves a new thread to the database.
     */
    fun saveThread(uid: String, imageUrl: Uri?, caption: String): Flow<Resource<Boolean>>

    /**
     * Fetches all threads created by a specific user.
     */
    fun fetchThreads(uid: String): Flow<Resource<List<PostData>>>

    /**
     * Retrieves data for a single thread by its ID.
     */
    fun getThreadData(threadId: String): Flow<Resource<PostData>>

    /**
     * Observes the database for any new threads being added in real-time.
     */
    fun observeNewThreads(): Flow<PostData>

    /**
     * Starts the background process of listening for new threads and sending notifications to followers.
     */
    suspend fun startNewThreadNotificationService()

    /**
     * Fetches the real-time home feed consisting of posts paired with their author's profile.
     */
    fun fetchHomeFeed(): Flow<Resource<List<Pair<PostData, User>>>>
}
