package com.example.finalproject.domain.Repository

import android.net.Uri
import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.model.PostData
import kotlinx.coroutines.flow.Flow

interface PostRepository {
    fun saveThread(uid: String, imageUrl: Uri?, caption: String): Flow<Resource<Boolean>> // For saving thread into db and shared pref
    fun fetchThreads(uid: String): Flow<Resource<List<PostData>>> // for fetching list of threads
    fun getThreadData(threadId: String): Flow<Resource<PostData>> // to get thread data
    fun observeNewThreads(): Flow<PostData> // For the notification logic
    suspend fun uploadImage(imageUri: Uri): Resource<String>
}