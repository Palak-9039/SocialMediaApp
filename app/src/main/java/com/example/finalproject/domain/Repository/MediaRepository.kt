package com.example.finalproject.domain.Repository

import android.net.Uri
import com.example.finalproject.Util.Resource

interface MediaRepository {
    suspend fun uploadImage(imageUri : Uri) : Resource<String>
}