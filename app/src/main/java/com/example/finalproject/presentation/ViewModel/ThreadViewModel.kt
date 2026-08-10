package com.example.finalproject.presentation.ViewModel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalproject.Util.NotificationHelper
import com.example.finalproject.Util.Resource
import com.example.finalproject.Util.SharedPrefsManager
import com.example.finalproject.domain.Repository.InteractionRepository
import com.example.finalproject.domain.Repository.PostRepository
import com.example.finalproject.domain.Repository.UserRepository
import com.example.finalproject.domain.model.CommentData
import com.example.finalproject.domain.model.PostData
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel responsible for managing thread-related data and interactions.
 * Handles fetching, creating, and observing threads, as well as comments and likes.
 *
 * @property interactionRepo Repository for handling user interactions like likes and comments.
 * @property postRepository Repository for handling thread/post data operations.
 * @property userRepository Repository for handling user-related data.
 * @property sharedPrefs Manager for local shared preferences.
 * @property notificationHelper Helper for sending OneSignal notifications.
 */
@HiltViewModel
class ThreadViewModel @Inject constructor(
    private val interactionRepo: InteractionRepository,
    private val postRepository: PostRepository,
    private val userRepository: UserRepository,
    private val sharedPrefs: SharedPrefsManager,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    private var newThreadsJob: Job? = null

    private val _postDetail = MutableStateFlow<Resource<PostData>>(Resource.Loading())
    /**
     * StateFlow representing the details of a specific post.
     */
    val postDetail = _postDetail.asStateFlow()

    private var _isPosted = MutableStateFlow<Resource<Boolean>?>(null)
    /**
     * StateFlow representing the status of a post operation (Success/Error/Loading).
     */
    var isPosted = _isPosted.asStateFlow()

    private val _threads = MutableStateFlow<Resource<List<PostData>>>(Resource.Loading())
    /**
     * StateFlow containing the list of threads to be displayed.
     */
    val threads = _threads.asStateFlow()


    private var _isLoading = MutableLiveData<Boolean>()
    /**
     * LiveData representing the loading state of general operations.
     */
    var isLoading: LiveData<Boolean> = _isLoading


    private var _commentsState = MutableStateFlow<Resource<List<CommentData>>>(Resource.Loading())
    /**
     * StateFlow containing the list of comments for a specific thread.
     */
    var commentsState = _commentsState.asStateFlow()


    /**
     * Fetches the details of a single post by its ID.
     * @param postId The ID of the post to retrieve.
     */
    fun getPostDetails(postId: String) {
        viewModelScope.launch {
            postRepository.getThreadData(postId).collect { result ->
                _postDetail.value = result
            }
        }
    }

    /**
     * Saves a new thread with an optional image and a caption.
     * @param imageUrl The local URI of the image to upload (optional).
     * @param caption The text content of the thread.
     */
    fun saveThread(imageUrl: Uri?, caption: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        viewModelScope.launch {
            // This one call in the repository handles Cloudinary AND Firebase
            postRepository.saveThread(uid, imageUrl, caption).collect { result ->
                _isPosted.value = result
            }
        }
    }

    /**
     * Fetches all threads created by a specific user.
     * @param uid The ID of the user whose threads are to be fetched.
     */
    fun fetchUserThreads(uid: String) {
        viewModelScope.launch {
            postRepository.fetchThreads(uid).collect { result ->
                _threads.value = result
            }
        }
    }

    /**
     * Resets the posted status state.
     */
    fun resetState() {
        _isPosted.value = null
    }

    /**
     * Starts listening for new threads in real-time to trigger local notifications.
     * Filters out threads already notified based on timestamps stored in [sharedPrefs].
     */
    fun listenForNewThreads() {
        newThreadsJob?.cancel()


        newThreadsJob = viewModelScope.launch {
            postRepository.observeNewThreads().collect { thread ->
                val lastNotifiedTimestamp = sharedPrefs.getLastNotifiedTimestamp()
                val threadId = thread.threadId ?: return@collect
                val userId = thread.uid ?: return@collect
                // Filter Logic
                if (thread.timestamp <= lastNotifiedTimestamp) return@collect


                val tokenResult = userRepository.getFollowerOneSignalIds(userId)

                if (tokenResult is Resource.Success) {
                    tokenResult.data?.forEach { token ->
                        notificationHelper.sendNotification(
                            title = "New Thread Posted!",
                            message = "Check out the latest thread!",
                            playerId = token
                        )
                    }
                    sharedPrefs.saveLastNotifiedTimestamp(thread.timestamp)
                    sharedPrefs.markNotificationAcknowledged(threadId)
                }
            }
        }
    }


    /**
     * Adds a new comment to a thread and triggers a notification.
     * @param threadId The ID of the thread to comment on.
     * @param commentText The text of the comment.
     */
    fun addComment(threadId: String, commentText: String) {
        if (commentText.isBlank()) return // Don't post empty comments
        viewModelScope.launch(Dispatchers.IO) {
            val result = interactionRepo.addComment(threadId, commentText)

            when (result) {
                is Resource.Success -> {
                    Log.d("AddComment", "Successfully posted")
                }

                is Resource.Error -> {
                    Log.d("AddComment", "Error: ${result.message}")
                }

                else -> {}
            }
        }

    }

    /**
     * Fetches comments for a specific thread in real-time.
     * @param threadId The ID of the thread whose comments are to be fetched.
     */
    fun fetchComments(threadId: String) {
        viewModelScope.launch {
            interactionRepo.fetchComments(threadId).collect { result ->
                _commentsState.value = result
            }
        }
    }

    /**
     * Sends a notification to the thread owner when someone comments on their thread.
     * Delegates logic to [interactionRepo].
     */
    fun sendCommentNotification(threadId: String, commentData: CommentData) {
        viewModelScope.launch {
            interactionRepo.sendCommentNotification(threadId, commentData)
        }
    }

    /**
     * Toggles the like status of a thread for the current user and sends a notification if liked.
     * @param threadId The ID of the thread to like/unlike.
     */
    fun toggleLike(threadId: String) {
        viewModelScope.launch {
            val result = interactionRepo.toggleLike(threadId)

            if (result is Resource.Success) {
                 val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
                 if (currentUserId != null) {
                     interactionRepo.sendLikeNotification(threadId, currentUserId)
                 }
            } else if (result is Resource.Error) {
                Log.e("LikeError", result.message.toString())
            }
        }
    }


    /**
     * Stops all active real-time listeners and cancels background jobs.
     */
    fun clearThreadListeners() {
        // Stopping the active coroutine collection immediately
        newThreadsJob?.cancel()
        newThreadsJob = null

        Log.d("ThreadViewModel", "All real-time thread pipelines manually dismantled.")
    }

    override fun onCleared() {
        super.onCleared()
        // Removing the listener when the ViewModel is cleared
        clearThreadListeners()
    }

}
