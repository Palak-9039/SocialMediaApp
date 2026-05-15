package com.example.finalproject.data.repository

import com.example.finalproject.Util.Resource
import com.example.finalproject.di.UsersReference
import com.example.finalproject.domain.Repository.AuthRepository
import com.example.finalproject.domain.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    @UsersReference private val userRef: DatabaseReference,
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase
) : AuthRepository {
    override val currentUser: FirebaseUser?
        get() = auth.currentUser

    override fun getUserData(uid: String): Flow<Resource<User>> = callbackFlow {
        trySend(Resource.Loading())

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val user = snapshot.getValue(User::class.java)
                if (user != null) {
                    trySend(Resource.Success(user))
                } else {
                    trySend(Resource.Error("User data is null"))
                }
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(Resource.Error(error.message))
            }

        }

        userRef.child(uid).addValueEventListener(listener)

        // This cleans up the listener when the Flow is closed
        awaitClose { userRef.child(uid).removeEventListener(listener) }
    }

    override fun login(email: String, password: String): Flow<Resource<FirebaseUser>> = flow {
        emit(Resource.Loading())

        try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val user = result.user

            if (user != null) {
                emit(Resource.Success(user))
            } else {
                emit(Resource.Error("User not found after login"))
            }
        } catch (e: Exception) {
            // If Firebase throws an error (wrong password, no internet)
            emit(Resource.Error(e.message ?: "An unknown error occurred"))
        }

    }

    override fun register(
        email: String,
        password: String,
        user: User
    ): Flow<Resource<FirebaseUser>> = flow {
        emit(Resource.Loading())

        try {
            //create user in firebase auth
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser =
                authResult.user ?: throw Exception("Registration Failed : User is null")

            // add the uid to our custom User model
            val newUser = user.copy(uid = firebaseUser.uid)

            //save the user details to realtime database
            userRef.child(firebaseUser.uid).setValue(newUser).await()

            // if both steps succeeded emit success
            emit(Resource.Success(firebaseUser))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "An unknown error occurred"))
        }
    }

    override fun logout(): Flow<Result<Unit>> {
        TODO("Not yet implemented")
    }

    override fun resetPassword(email: String): Flow<Result<Unit>> {
        TODO("Not yet implemented")
    }


}