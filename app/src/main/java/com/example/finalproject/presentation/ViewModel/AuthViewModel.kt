package com.example.finalproject.presentation.ViewModel

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalproject.Util.Resource
import com.example.finalproject.Util.SharedPrefsManager
import com.example.finalproject.domain.Repository.AuthRepository
import com.example.finalproject.domain.Repository.MediaRepository
import com.example.finalproject.domain.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.FirebaseDatabase
import com.onesignal.OneSignal
import com.onesignal.OneSignal.OSExternalUserIdUpdateCompletionHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val mediaRepository: MediaRepository,
    private val sharedPrefs: SharedPrefsManager
) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseDatabase.getInstance()

    private val userRef = database.getReference("users")

    private val _firebaseUser = MutableStateFlow<FirebaseUser?>(null)
    var firebaseUser: StateFlow<FirebaseUser?> = _firebaseUser.asStateFlow()

    private var _error = MutableStateFlow<String?>(null)
    var error: StateFlow<String?> = _error.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val isUserLoggedIn: Boolean
        get() = authRepository.currentUser != null

    init {
        setupAuthStateListener()
    }

    private fun setupAuthStateListener() {
        val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            _firebaseUser.value = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(authStateListener)
    }

    fun isUserFullyLoggedIn(): Boolean {
        val hasFirebaseSession = authRepository.currentUser != null
        val hasLocalData = sharedPrefs.getName().isNotEmpty()

        return hasFirebaseSession && hasLocalData
    }


    fun login(email: String, password: String) {
        authRepository.login(email, password).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _isLoading.value = true
                }

                is Resource.Success -> {
                    // Login Auth successful
                    _firebaseUser.value = result.data

                    // Now triggering the data fetch using the UID
                    result.data?.uid?.let { uid ->
                        fetchUserData(uid)
                        onUserLoggedIn(uid)
                    }
                }

                is Resource.Error -> {
                    _isLoading.value = false
                    _error.value = result.message ?: "An error occurred"
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun fetchUserData(uid: String) {
        authRepository.getUserData(uid).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _isLoading.value = true
                }

                is Resource.Success -> {
                    _isLoading.value = false
                    result.data?.let { user ->
                        Log.d("AuthViewModel", "User Data: ${user.name}")
                        sharedPrefs.storeData(
                            name = user.name,
                            userName = user.userName,
                            email = user.email,
                            uid = user.uid ?: return@let,
                            imageUrl = user.imageUrl
                        )
                        Log.d("AuthViewModel", "User data synced locally")
                    }
                }

                is Resource.Error -> {
                    _isLoading.value = false
                    _error.value = result.message
                }
            }

        }.launchIn(viewModelScope)
    }

    private fun register(
        email: String,
        password: String,
        name: String,
        userName: String,
        imageUrl: String?
    ) {

        val userObject = User(
            name = name,
            userName = userName,
            email = email,
            imageUrl = imageUrl
        )
        authRepository.register(email, password, userObject).onEach { result ->
            when (result) {
                is Resource.Loading -> {
                    _isLoading.value = true
                }

                is Resource.Success -> {
                    _isLoading.value = false
                    _firebaseUser.value = result.data

                    result.data?.uid?.let { uid ->
                        // save to shared preferences locally
                        sharedPrefs.storeData(name, userName, email, uid, imageUrl)

                        //handle onesignal
                        onUserLoggedIn(uid)

                    }
                }

                is Resource.Error -> {
                    _isLoading.value = false
                    _error.value = result.message
                }
            }

        }.launchIn(viewModelScope)
    }


    fun registerWithImage(
        email: String,
        pass: String,
        name: String,
        userName: String,
        imageUri: android.net.Uri
    ) {
        viewModelScope.launch {
            _isLoading.value = false
            _error.value = null

            // first Upload the image
            val uploadResult = mediaRepository.uploadImage(imageUri)

            when (uploadResult) {
                is Resource.Loading -> {
                    _isLoading.value = true
                }

                is Resource.Success -> {
                    val uploadedUrl = uploadResult.data
                    register(email, pass, name, userName, uploadedUrl)
                }

                is Resource.Error -> {
                    _isLoading.value = false
                    _error.value = uploadResult.message ?: "Image upload failed"
                }
            }
        }
    }

    private fun saveOneSignalIdToDatabase(userId: String, oneSignalId: String) {
        val db = FirebaseDatabase.getInstance()
        val userRef = db.getReference("users").child(userId)
        userRef.child("oneSignalId").setValue(oneSignalId)
            .addOnSuccessListener {
                Log.d("OneSignal", "OneSignal ID saved for user: $userId")
            }
            .addOnFailureListener { e ->
                Log.e("OneSignal", "Failed to save OneSignal ID", e)
            }
    }

    private fun onUserLoggedIn(userId: String) {
        OneSignal.getDeviceState()?.userId?.let { oneSignalId ->
            Log.d("OneSignal", "OneSignal ID: $oneSignalId")
            OneSignal.setExternalUserId(userId) // This is the key line!
            Log.d("OneSignal", "External User ID set to: $userId")
            saveOneSignalIdToDatabase(userId, oneSignalId)
        }
    }

    fun signOut() {

        val userId = auth.currentUser?.uid

        OneSignal.removeExternalUserId(object : OSExternalUserIdUpdateCompletionHandler {
            override fun onSuccess(results: org.json.JSONObject) {
                Log.i("OneSignal", "Successfully removed external user ID: $results")
                // Now, sign out of Firebase Authentication
                auth.signOut()
                _firebaseUser.value = null
                Log.d("OneSignal", "Firebase logout called")

                // Remove the onesignal id from the database
                if (userId != null) {
                    removeOneSignalIdFromDatabase(userId)
                }
            }

            override fun onFailure(error: OneSignal.ExternalIdError) {
                Log.e("OneSignal", "Failed to remove external user ID: ${error.message}")
            }
        })
    }

    fun resetPassword(email: String, context: Context) {


        FirebaseAuth.getInstance()
            .sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(context, "Password reset email sent", Toast.LENGTH_SHORT).show()
                    Log.d("password update", "email sent to ${email}")
                } else {
                    Toast.makeText(
                        context,
                        "Failed to send reset email: ${task.exception?.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }


    fun removeOneSignalIdFromDatabase(userId: String) {
        val db = FirebaseDatabase.getInstance()
        val userRef = db.getReference("users").child(userId)
        userRef.child("oneSignalId").removeValue()
            .addOnSuccessListener {
                Log.d("OneSignal", "OneSignal ID removed from database for user: $userId")
            }
            .addOnFailureListener { e ->
                Log.e("OneSignal", "Failed to remove OneSignal ID from database", e)
            }
    }
}