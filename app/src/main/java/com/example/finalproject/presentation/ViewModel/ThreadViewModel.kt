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
import com.example.finalproject.domain.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@HiltViewModel
class ThreadViewModel @Inject constructor(
    private val interactionRepo: InteractionRepository,
    private val postRepository: PostRepository,
    private val userRepository: UserRepository,
    private val sharedPrefs: SharedPrefsManager,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    private var newThreadsJob: Job? = null

    //after changes
    private val _postDetail = MutableStateFlow<Resource<PostData>>(Resource.Loading())
    val postDetail = _postDetail.asStateFlow()

    private var _isPosted = MutableStateFlow<Resource<Boolean>?>(null)
    var isPosted = _isPosted.asStateFlow()

    private val _threads = MutableStateFlow<Resource<List<PostData>>>(Resource.Loading())
    val threads = _threads.asStateFlow()


    var db = FirebaseDatabase.getInstance()
    private var threadRef = db.getReference("threads")
    private var userRef = db.getReference("users")


    private var _isLoading = MutableLiveData<Boolean>()
    var isLoading: LiveData<Boolean> = _isLoading


    private var threadListener: ChildEventListener? = null
    private var isListening = false

    private var _commentsState = MutableStateFlow<Resource<List<CommentData>>>(Resource.Loading())
    var commentsState = _commentsState.asStateFlow()

    private var currentThreadId: String? = null


    fun getPostDetails(postId: String) {
        viewModelScope.launch {
            postRepository.getThreadData(postId).collect { result ->
                _postDetail.value = result
            }
        }
    }

    fun saveThread(imageUrl: Uri?, caption: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        viewModelScope.launch {
            // This one call in the repository handles Cloudinary AND Firebase
            postRepository.saveThread(uid, imageUrl, caption).collect { result ->
                _isPosted.value = result
            }
        }
    }

    // Fetching threads for a user
    fun fetchUserThreads(uid: String) {
        viewModelScope.launch {
            postRepository.fetchThreads(uid).collect { result ->
                _threads.value = result
            }
        }
    }

    fun resetState() {
        _isPosted.value = null
    }

    // Listening for new threads for notifications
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


    //Comment feature related functions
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

    private var commentListener: ValueEventListener? = null
    fun fetchComments(threadId: String) {
        viewModelScope.launch {
            interactionRepo.fetchComments(threadId).collect { result ->
                _commentsState.value = result
            }
        }
    } // repo done

    fun sendCommentNotification(threadId: String, commentData: CommentData) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val threadSnapshot = threadRef.child(threadId).get().await()
                val threadData = threadSnapshot.getValue(PostData::class.java) ?: return@launch

                val threadOwnerId = threadData.uid

                if (commentData.userId == threadOwnerId) {
                    Log.d(
                        "Notification",
                        "User commented on their own thread, no notification sent."
                    )
                    return@launch
                }

                val commenterUsername = commentData.userName ?: "Someone"

                val threadOwnerUserSnapshot = userRef.child(threadOwnerId!!).get().await()
                val threadOwnerOnesignalId =
                    threadOwnerUserSnapshot.getValue(User::class.java)?.oneSignalId

                if (threadOwnerOnesignalId != null) {
                    notificationHelper.sendNotification(
                        title = "New Comment",
                        message = "$commenterUsername commented on your thread!",
                        playerId = threadOwnerOnesignalId
                    )
                } else {
                    Log.e("Notification", "Thread owner's OneSignal ID not found.")
                }


            } catch (e: Exception) {
                Log.e("Comments", "Error sending notification: ${e.message}")
            }
        }
    }

    // Likes feature related functions
    fun toggleLike(threadId: String) {
        viewModelScope.launch {
            val result = interactionRepo.toggleLike(threadId)

            when (result) {
                is Resource.Success -> {
                    // trigger notification
                }

                is Resource.Error -> {
                    Log.e("LikeError", result.message.toString())
                }

                else -> {}
            }
        }
    }

    private fun sendLikeNotification(threadData: PostData, likerUserId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val threadOwnerId = threadData.uid

                // Don't send a notification if the user likes their own thread
                if (likerUserId == threadOwnerId) {
                    Log.d("Notification", "User liked their own thread, no notification sent.")
                    return@launch
                }

                // Get the liker's username
                val likerUserSnapshot = userRef.child(likerUserId).get().await()
                val likerUsername =
                    likerUserSnapshot.getValue(User::class.java)?.userName ?: "Someone"

                // Get the thread owner's OneSignal Player ID
                val threadOwnerUserSnapshot = userRef.child(threadOwnerId!!).get().await()
                val threadOwnerPlayerId =
                    threadOwnerUserSnapshot.getValue(User::class.java)?.oneSignalId

                if (threadOwnerPlayerId != null) {
                    // Send the notification
                    notificationHelper.sendNotification(
                        title = "Liked thread",
                        message = "$likerUsername liked your thread",
                        threadOwnerPlayerId
                    )
                } else {
                    Log.e("Notification", "Thread owner's OneSignal ID not found.")
                }
            } catch (e: Exception) {
                Log.e("Notification", "Error sending notification: ${e.message}")
            }
        }
    }


    fun clearThreadListeners() {
        // Stopping the active coroutine collection immediately
        newThreadsJob?.cancel()
        newThreadsJob = null

        // Cleaning up the other local listeners just to be safe
        threadListener?.let { threadRef.removeEventListener(it) }
        isListening = false

        Log.d("ThreadViewModel", "All real-time thread pipelines manually dismantled.")
    }

    override fun onCleared() {
        super.onCleared()
        // Removing the listener when the ViewModel is cleared
        clearThreadListeners()

        commentListener?.let {
            currentThreadId?.let { threadId ->
                threadRef.child(threadId).child("comments").removeEventListener(it)
            }
        }
    }

}
