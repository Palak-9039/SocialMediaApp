package com.example.finalproject.presentation.ViewModel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.Repository.UserRepository
import com.example.finalproject.domain.model.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel responsible for managing user-related UI state and actions.
 *
 * @property userRepository Repository for handling user data operations.
 */
@HiltViewModel
class UserViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _userData = MutableStateFlow<Resource<User>>(Resource.Loading())
    /**
     * StateFlow representing the current observed user's data.
     */
    val userData: StateFlow<Resource<User>> = _userData.asStateFlow()

    private val _followersList = MutableStateFlow<Resource<List<String>>>(Resource.Loading())
    /**
     * StateFlow containing the list of follower IDs.
     */
    val followersList: StateFlow<Resource<List<String>>> = _followersList.asStateFlow()

    private val _followingList = MutableStateFlow<Resource<List<String>>>(Resource.Loading())
    /**
     * StateFlow containing the list of following IDs.
     */
    val followingList: StateFlow<Resource<List<String>>> = _followingList.asStateFlow()

    private var userJob: Job? = null
    private var followersJob: Job? = null
    private var followingJob: Job? = null
    private var notificationJob: Job? = null

    /**
     * Starts listening to real-time updates for a user's profile.
     */
    fun listenToUser(userId: String, context: Context) {
        userJob?.cancel()
        userJob = viewModelScope.launch {
            userRepository.listenToUser(userId).collect {
                _userData.value = it
            }
        }
    }

    /**
     * Performs a follow action and triggers a notification.
     */
    fun followUser(targetUserId: String, currentUserId: String) {
        viewModelScope.launch {
            userRepository.followUser(targetUserId, currentUserId)
            // Notifications are handled by the repository's notification service
        }
    }

    /**
     * Fetches and listens to the followers list of a user.
     */
    fun getFollowers(userId: String) {
        followersJob?.cancel()
        followersJob = viewModelScope.launch {
            userRepository.getFollowers(userId).collect {
                _followersList.value = it
            }
        }
    }

    /**
     * Fetches and listens to the following list of a user.
     */
    fun getFollowing(userId: String) {
        followingJob?.cancel()
        followingJob = viewModelScope.launch {
            userRepository.getFollowing(userId).collect {
                _followingList.value = it
            }
        }
    }

    /**
     * Starts the background service to listen for new followers and send notifications.
     */
    fun listenForNewFollowers(userId: String) {
        notificationJob?.cancel()
        notificationJob = viewModelScope.launch {
            userRepository.startNewFollowerNotificationService(userId)
        }
    }

    /**
     * Stops all active real-time listeners.
     */
    fun clearAllListeners() {
        userJob?.cancel()
        followersJob?.cancel()
        followingJob?.cancel()
        notificationJob?.cancel()
        Log.d("UserViewModel", "All real-time user listeners successfully dismantled.")
    }

    override fun onCleared() {
        super.onCleared()
        clearAllListeners()
    }
}
