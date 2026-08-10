package com.example.finalproject.data.repository

import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.finalproject.Util.Resource
import com.example.finalproject.di.ThreadsReference
import com.example.finalproject.domain.Repository.MediaRepository
import com.example.finalproject.domain.Repository.PostRepository
import com.example.finalproject.domain.model.PostData
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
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
 */
class PostRepositoryImpl @Inject constructor(
    private val mediaRepository: MediaRepository,
    @ThreadsReference private val threadRef: DatabaseReference,
) : PostRepository {


    /**
     * Saves a new thread to the database.
     *
     * This process involves:
     * 1. Uploading the image to Cloudinary if provided.
     * 2. Generating a unique thread ID and timestamp.
     * 3. Saving the [PostData] object to Firebase Realtime Database.
     *
     * @param uid The unique identifier of the user creating the thread.
     * @param imageUrl The local URI of the image to be uploaded, if any.
     * @param caption The text content of the thread.
     * @return A [Flow] emitting [Resource.Loading], then [Resource.Success] or [Resource.Error].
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

            //handle the Cloudinary Upload if an image exists
            if (imageUrl != null) {
                val uploadResult = mediaRepository.uploadImage(imageUrl)
                if (uploadResult is Resource.Success) {
                    finalImageUrl = uploadResult.data ?: ""
                } else {
                    // If image fails, we stop here and show the error
                    emit(Resource.Error(uploadResult.message ?: "Image upload failed"))
                    return@flow
                }
            }

            // Prepare the Timestamp and Object
            val currentDateTime = LocalDateTime.now(ZoneOffset.UTC)
            val threadTimestamp = currentDateTime.format(DateTimeFormatter.ISO_DATE_TIME)
            val threadId = threadRef.push().key ?: throw Exception("Push key is null")

            val threadObject = PostData(
                uid = uid,
                imageUrl = finalImageUrl, // Using the new URL from Cloudinary
                caption = caption,
                timestamp = threadTimestamp,
                likes = emptyMap(),
                threadId = threadId,
                comments = emptyMap()
            )

            // 3. Save to Firebase
            threadRef.child(threadId).setValue(threadObject).await()

            emit(Resource.Success(true))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Failed to save the thread"))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Fetches all threads created by a specific user.
     *
     * @param uid The ID of the user whose threads are to be fetched.
     * @return A [Flow] emitting a list of [PostData] wrapped in a [Resource].
     */
    override fun fetchThreads(uid: String): Flow<Resource<List<PostData>>> = flow {
        emit(Resource.Loading())
        try {
            // Query Firebase and wait for the result
            val snapshot =
                threadRef.orderByChild("uid")
                    .equalTo(uid)
                    .get()
                    .await()

            val resultList = snapshot.children.reversed().mapNotNull {
                it.getValue(PostData::class.java)
            }

            emit(Resource.Success(resultList)) // Passing the list back
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Could not fetch the threads")) // showing error
        }
    }.flowOn(Dispatchers.IO)


    /**
     * Retrieves data for a single thread by its ID.
     *
     * @param threadId The unique ID of the thread.
     * @return A [Flow] emitting the [PostData] for the specified ID.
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
            emit(
                Resource.Error(
                    e.localizedMessage ?: "An unexpected error occurred"
                )
            )
        }
    }

    /**
     * Observes the database for any new threads being added in real-time.
     *
     * @return A [Flow] that emits [PostData] every time a new thread is created.
     */
    override fun observeNewThreads(): Flow<PostData> = callbackFlow {
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                snapshot.getValue(PostData::class.java)?.let { trySend(it) }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}

            override fun onChildRemoved(snapshot: DataSnapshot) {}

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}

            override fun onCancelled(error: DatabaseError) {
                Log.w("PostRepository", "Database stream cancelled: ${error.message}")
                close()
            }
        }
        threadRef.addChildEventListener(listener)
        awaitClose { threadRef.removeEventListener(listener) }
    }


}
