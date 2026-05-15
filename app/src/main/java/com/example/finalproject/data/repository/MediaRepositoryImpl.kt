package com.example.finalproject.data.repository

import android.content.Context
import android.net.Uri
import com.example.finalproject.BuildConfig
import com.example.finalproject.Util.Resource
import com.example.finalproject.data.remote.ImageUploading.generateSignature
import com.example.finalproject.data.remote.api.CloudinaryApi
import com.example.finalproject.domain.Repository.MediaRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import javax.inject.Inject

class MediaRepositoryImpl @Inject constructor(
    private val cloudinaryApi : CloudinaryApi,
    @ApplicationContext private val context : Context
): MediaRepository {
    //All image uploading functions
    //Now any ViewModel that needs to upload an image  calls this one function.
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