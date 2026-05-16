package com.example.finalproject.domain.Repository

import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.model.User
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: FirebaseUser?
    fun getUserData(uid: String): Flow<Resource<User>>
    fun login(email: String, password: String): Flow<Resource<FirebaseUser>>
    fun register(email: String, password: String, user: User): Flow<Resource<FirebaseUser>>
    fun logout(): Flow<Resource<Unit>>
    fun resetPassword(email: String): Flow<Result<Unit>>
}