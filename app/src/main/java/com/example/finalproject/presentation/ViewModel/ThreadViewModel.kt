package com.example.finalproject.presentation.ViewModel

import com.example.finalproject.Util.SharedPrefsManager
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalproject.Util.NotificationHelper
import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.Repository.PostRepository
import com.example.finalproject.domain.Repository.userReposotoryy
import com.example.finalproject.domain.model.CommentData
import com.example.finalproject.domain.model.PostData
import com.example.finalproject.domain.model.User
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.firestore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@HiltViewModel
class ThreadViewModel @Inject constructor(
    private val postRepository: PostRepository,
    private val userRepository : userReposotoryy,
    private val sharedPrefs: SharedPrefsManager,
    private val notificationHelper : NotificationHelper
) : ViewModel() {
   //after changes
    private val _postDetail = MutableStateFlow<Resource<PostData>>(Resource.Loading())
    val postDetail = _postDetail.asStateFlow()

    private var _isPosted = MutableStateFlow<Resource<Boolean>?>(null)
    var isPosted = _isPosted.asStateFlow()

    private val _threads = MutableStateFlow<Resource<List<PostData>>>(Resource.Loading())
    val threads = _threads.asStateFlow()

    private var initialThreadsLoaded = false // Add this flag
    private var lastProcessedTimestamp: String? = null


    var db = FirebaseDatabase.getInstance()
    var threadRef = db.getReference("threads")
    var userRef = db.getReference("users")
    var firestore = Firebase.firestore


    private var _isLoading = MutableLiveData<Boolean>()
    var isLoading: LiveData<Boolean> = _isLoading




    private var threadListener: ChildEventListener? = null
    private var isListening = false



    private val _comments = mutableStateMapOf<String, List<CommentData>>()
    val comments: Map<String, List<CommentData>> = _comments

    private var currentThreadId: String? = null



    fun getPostDetails(postId: String){
        viewModelScope.launch {
            postRepository.getThreadData(postId).collect { result ->
                _postDetail.value = result
            }
        }
    }

    fun saveThread(imageUrl: Uri?, caption : String) {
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
        viewModelScope.launch {
            postRepository.observeNewThreads().collect { thread ->
                val lastNotifiedTimestamp = sharedPrefs.getLastNotifiedTimestamp()
                val threadId = thread.threadId?:return@collect
                val userId = thread.uid ?: return@collect
                // Filter Logic
                if (thread.timestamp <= lastNotifiedTimestamp) return@collect


                val tokenResult = userRepository.getFollowerOneSignalIds(userId)

                if (tokenResult is Resource.Success) {
                    tokenResult.data?.forEach { token ->
                        // 77245553321` z j[30S/123
                        // '+
                        // 5589*+9jend Notification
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

    fun getUser(userId : String?,onResult: (User?) -> Unit){
        viewModelScope.launch (Dispatchers.IO){
            if (userId == null) {
                Log.e("ThreadViewModel", "getUser called with null userId")
                onResult(null)
                return@launch // Exit the coroutine early
            }
            try {
                val snapshot = userRef.child(userId).get().await()
                val user = snapshot.getValue(User::class.java)
                onResult(user)
            } catch (e: Exception) {
                Log.e("ThreadViewModel", "Error getting user data: ${e.message}")
                onResult(null)
            }
        }
    }

    //Comment feature related functions
    fun addComment(threadId: String, commentText : String){
        viewModelScope.launch(Dispatchers.IO) {
            try{
                val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
                val currentUserSnapshot = userRef.child(currentUserId!!).get().await()

                val currentUserName = currentUserSnapshot.getValue(User::class.java)?.userName ?: "Unknown"

                val commentId = threadRef.child(threadId).child("comments")
                    .push().key
                val commentData = CommentData(
                    commentId = commentId,
                    userId =currentUserId,
                    userName = currentUserName,
                    comment = commentText,
                    timestamp = System.currentTimeMillis()
                )

                threadRef.child(threadId).child("comments").child(commentId!!)
                    .setValue(commentData).await()

                sendCommentNotification(threadId,commentData)

            }catch (e:Exception){
                Log.e("Comments","Error in adding comment : ${e.message}")
            }
        }

    }
    private var commentListener: ValueEventListener? = null


    fun fetchComments(threadId : String){
        commentListener?.let {
            threadRef.child(threadId).child("comments").removeEventListener(it)
        }

//        _comments.value = emptyList()
        currentThreadId = threadId
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val commentRef = threadRef.child(threadId).child("comments")

                commentListener = commentRef.addValueEventListener(object : ValueEventListener{
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val fetchedComments  = mutableListOf<CommentData>()
                        for (commentSnapshot in snapshot.children){
                            val comment = commentSnapshot.getValue(CommentData::class.java)
                            comment?.let { fetchedComments.add(comment) }
                        }
                        _comments[threadId] = fetchedComments.sortedBy { it.timestamp }
                        Log.d("CommentsScreen","comments are : ${comments[threadId]}")
                    }

                    override fun onCancelled(error: DatabaseError) {
                        Log.e("ThreadViewModel", "Error fetching comments: ${error.message}")
                        _comments[threadId] = emptyList()
                    }

                })
            }catch (e : Exception){
                Log.e("ThreadViewModel", "Error fetching comments: ${e.message}")
               _comments[threadId] = emptyList()
            }
        }
    }
    fun sendCommentNotification(threadId: String,commentData: CommentData){
        viewModelScope.launch (Dispatchers.IO){
            try {
                val threadSnapshot = threadRef.child(threadId).get().await()
                val threadData = threadSnapshot.getValue(PostData::class.java)?:return@launch

                val threadOwnerId = threadData.uid

                if(commentData.userId == threadOwnerId){
                    Log.d("Notification", "User commented on their own thread, no notification sent.")
                    return@launch
                }

                val commenterUsername = commentData.userName ?: "Someone"

                val threadOwnerUserSnapshot = userRef.child(threadOwnerId!!).get().await()
                val threadOwnerOnesignalId = threadOwnerUserSnapshot.getValue(User::class.java)?.oneSignalId

                if(threadOwnerOnesignalId != null){
                    notificationHelper.sendNotification(
                        title = "New Comment",
                        message = "$commenterUsername commented on your thread!",
                        playerId = threadOwnerOnesignalId
                    )
                }else{
                    Log.e("Notification", "Thread owner's OneSignal ID not found.")
                }


            }catch (e : Exception){
                Log.e("Comments", "Error sending notification: ${e.message}")
            }
        }
    }
    // Likes feature related functions
    fun toggleLike(threadId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val threadRef = threadRef.child(threadId)
                val threadSnapshot = threadRef.get().await()
                if (!threadSnapshot.exists()) {
                    Log.e("toggleLike", "Thread does not exist in Firebase: $threadId")
                    return@launch
                }

                val threadData = threadSnapshot.getValue(PostData::class.java)
                println("threadData is : ${threadData}")
                threadData?.let {
                    val currentLikes = it.likes.toMutableMap()
                    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
                    println("userid is : $currentUserId")

                    if (currentUserId != null) {
                        if (currentLikes.containsKey(currentUserId)) {
                            currentLikes.remove(currentUserId)
                        } else {
                            currentLikes[currentUserId] = true
                        }
                        threadRef.child("likes").setValue(currentLikes).await()

                        sendLikeNotification(threadData,currentUserId)
                    }

                }
            } catch (e: Exception) {
                Log.e("ThreadViewModel", "Error toggling like: ${e.message}")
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
                val likerUsername = likerUserSnapshot.getValue(User::class.java)?.userName ?: "Someone"

                // Get the thread owner's OneSignal Player ID
                val threadOwnerUserSnapshot = userRef.child(threadOwnerId!!).get().await()
                val threadOwnerPlayerId = threadOwnerUserSnapshot.getValue(User::class.java)?.oneSignalId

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



    override fun onCleared() {
        super.onCleared()
        // Remove the listener when the ViewModel is cleared
        if (threadListener != null) {
            threadListener?.let { threadRef.removeEventListener(it) }
            isListening = false
        }

        commentListener?.let {
            currentThreadId?.let { threadId ->
                threadRef.child(threadId).child("comments").removeEventListener(it)
            }
        }
    }

}
