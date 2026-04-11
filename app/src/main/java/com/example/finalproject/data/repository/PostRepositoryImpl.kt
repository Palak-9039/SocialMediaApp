package com.example.finalproject.data.repository

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import com.example.finalproject.BuildConfig
import com.example.finalproject.Util.Resource
import com.example.finalproject.data.remote.ImageUploading.CloudinaryApi
import com.example.finalproject.data.remote.ImageUploading.generateSignature
import com.example.finalproject.di.ThreadsReference
import com.example.finalproject.domain.Repository.PostRepository
import com.example.finalproject.domain.model.PostData
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class PostRepositoryImpl @Inject constructor(
    @ThreadsReference private val threadRef: DatabaseReference,
    private val cloudinaryApi: CloudinaryApi,
    private val firestore: FirebaseFirestore,
    @ApplicationContext private val context: Context
) : PostRepository {


    @RequiresApi(Build.VERSION_CODES.O)
    //unnecessary function all the same work done in upload thread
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
                val uploadResult = uploadImage(imageUrl)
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
            emit(Resource.Error(e.localizedMessage ?: "Failed to save thread"))
        }
    }.flowOn(Dispatchers.IO)

    override fun fetchThreads(uid: String): Flow<Resource<List<PostData>>> = flow {
        emit(Resource.Loading()) // loading
        try {
            // Query Firebase and wait for the result
            val snapshot = threadRef.orderByChild("uid") // Ensure this matches your ThreadData field
                .equalTo(uid)
                .get()
                .await()

            val resultList = snapshot.children.reversed().mapNotNull {
                it.getValue(PostData::class.java)
            }

            emit(Resource.Success(resultList)) // Passing the list back
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Could not fetch threads")) // showing error
        }
    }.flowOn(Dispatchers.IO)


    override fun getThreadData(threadId: String): Flow<Resource<PostData>> = flow {
        emit(Resource.Loading()) // telling ui we are loading
        try{
            val snapshot = threadRef.child(threadId).get().await()
            val threadData = snapshot.getValue(PostData::class.java)

            if(threadData != null){
                emit(Resource.Success(threadData))
            }else{
                emit(Resource.Error("Thread not found"))
            }
        }catch (e : Exception){
            emit(Resource.Error(e.localizedMessage ?: "An unexpected error occurred")) // handling error
        }
    }

    override fun observeNewThreads(): Flow<PostData> = callbackFlow {
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                snapshot.getValue(PostData::class.java)?.let { trySend(it) }
            }
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}

            override fun onChildRemoved(snapshot: DataSnapshot) {}

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}

            override fun onCancelled(error: DatabaseError) {
               close(error.toException())
            }
        }
        threadRef.addChildEventListener(listener)
        awaitClose{threadRef.removeEventListener(listener)}
    }


    //All image uploading functions
    // Now any ViewModel that needs to upload an image  calls this one function.
    override suspend fun uploadImage(imageUri: Uri): Resource<String> = withContext(Dispatchers.IO) {
        try {
            val timestamp = (System.currentTimeMillis() / 1000).toString()
            val params = mapOf(
                "timestamp" to timestamp,
                "upload_preset" to BuildConfig.CLOUDINARY_UPLOAD_PRESET
            )
            val signature = generateSignature(params, BuildConfig.CLOUDINARY_API_SECRET)

            val response = cloudinaryApi.uploadImage(
                cloudName = "dtpabbz9d",
                file = uriToMultipart(imageUri), // Internal private helper
                preset = createPart(BuildConfig.CLOUDINARY_UPLOAD_PRESET),
                apiKey = createPart(BuildConfig.CLOUDINARY_API_KEY),
                timestamp = createPart(timestamp),
                signature = createPart(signature)
            )

            if (response.isSuccessful) {
                Resource.Success(response.body()!!.secure_url)
            } else {
                Resource.Error("Cloudinary Error: ${response.message()}")
            }
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Network Error")
        }
    }



    private fun uriToMultipart(uri: Uri): MultipartBody.Part {
        val inputStream = context.contentResolver.openInputStream(uri)
        val file = File.createTempFile("upload", ".jpg", context.cacheDir)
        file.outputStream().use { inputStream?.copyTo(it) }

        val requestBody = file.asRequestBody("image/*".toMediaTypeOrNull())
        return MultipartBody.Part.createFormData("file", file.name, requestBody)
    }

    private fun createPart(value: String): RequestBody {
        return value.toRequestBody("text/plain".toMediaTypeOrNull())
    }

}