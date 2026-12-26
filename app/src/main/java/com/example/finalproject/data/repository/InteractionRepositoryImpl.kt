package com.example.finalproject.data.repository

import android.util.Log
import com.example.finalproject.Util.NotificationHelper
import com.example.finalproject.Util.Resource
import com.example.finalproject.Util.SharedPrefsManager
import com.example.finalproject.domain.Repository.InteractionRepository
import com.example.finalproject.domain.model.CommentData
import com.example.finalproject.domain.model.PostData
import com.example.finalproject.domain.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Implementation of [InteractionRepository] using Firebase Realtime Database.
 *
 * @property db The Firebase Realtime Database instance.
 * @property auth The FirebaseAuth instance for identifying the current user.
 * @property sharedPrefs Manager for accessing local user data.
 * @property notificationHelper Helper utility for sending OneSignal push notifications.
 */
class InteractionRepositoryImpl @Inject constructor(
    private val db: FirebaseDatabase,
    private val auth: FirebaseAuth,
    private val sharedPrefs: SharedPrefsManager,
    private val notificationHelper: NotificationHelper
) : InteractionRepository {

    private val threadRef = db.getReference("threads")
    private val userRef = db.getReference("users")


    /**
     * Toggles a "like" for the current user on the specified thread using a Firebase transaction
     * to ensure atomicity.
     *
     * @param threadId The ID of the thread to toggle like on.
     * @return [Resource.Success] if the transaction was attempted, [Resource.Error] otherwise.
     */
    override suspend fun toggleLike(threadId: String): Resource<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val currentUserId =
                    auth.currentUser?.uid ?: return@withContext Resource.Error("User not logged in")
                val likesRef = threadRef.child(threadId).child("likes")

                likesRef.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(mutableData: MutableData): Transaction.Result {
                        val likes =
                            mutableData.value as? MutableMap<String, Boolean> ?: mutableMapOf()

                        if (likes.containsKey(currentUserId)) {
                            likes.remove(currentUserId)
                        } else {
                            likes[currentUserId] = true
                        }

                        mutableData.value = likes
                        return Transaction.success(mutableData)
                    }

                    override fun onComplete(
                        error: DatabaseError?,
                        committed: Boolean,
                        currentData: DataSnapshot?
                    ) {
                        //transaction finished
                    }
                })

                Resource.Success(Unit)
            } catch (e: Exception) {
                Resource.Error(e.message ?: "Unknown Error")
            }
        }

    /**
     * Creates and saves a new comment to the thread's comment node.
     * Uses [sharedPrefs] to enrich the comment with the current user's profile information.
     *
     * @param threadId The ID of the thread to add a comment to.
     * @param commentText The content of the comment.
     * @return [Resource.Success] if saved, [Resource.Error] if an exception occurs.
     */
    override suspend fun addComment(threadId: String, commentText: String): Resource<Unit> =
        withContext(Dispatchers.IO) {
            try {
                // getting current user ID
                val currentUserId =
                    auth.currentUser?.uid ?: return@withContext Resource.Error("User not logged in")

                // pulling user details from SharedPrefs
                val userName = sharedPrefs.getUserName()
                val userImage = sharedPrefs.getImage()

                val commentsRef = threadRef.child(threadId).child("comments").push()
                val commentId = commentsRef.key ?: return@withContext Resource.Error("Firebase Error")

                // creating new comment object
                val newComment = CommentData(
                    commentId = commentId,
                    userId = currentUserId,
                    userName = userName,
                    comment = commentText,
                    imgUrl = userImage,
                    timestamp = System.currentTimeMillis()
                )

                // saving to firebase
                commentsRef.setValue(newComment).await()

                // Automatically trigger notification to thread owner
                sendCommentNotification(threadId, newComment)

                Resource.Success(Unit)
            } catch (e: Exception) {
                Resource.Error(e.message ?: "Failed to post comment")
            }
        }

    /**
     * Listens for changes in the comments node of a specific thread.
     * Emits the full list of comments whenever any data change occurs.
     *
     * @param threadId The ID of the thread whose comments are being observed.
     * @return A [Flow] emitting the updated list of comments.
     */
    override fun fetchComments(threadId: String): Flow<Resource<List<CommentData>>> = callbackFlow {
        // setting initial state to loading
        trySend(Resource.Loading())

        val commentRef = threadRef.child(threadId).child("comments")

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val fetchedComments = snapshot.children.mapNotNull {
                    it.getValue(CommentData::class.java)
                }.sortedByDescending { it.timestamp }
                trySend(Resource.Success(fetchedComments))
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(Resource.Error(error.message))
            }
        }

        commentRef.addValueEventListener(listener)

        // cleaning the listener when the Flow is closed
        awaitClose {
            commentRef.removeEventListener(listener)
        }
    }

    /**
     * Resolves the thread owner and sends them a notification about a new comment.
     * Bypasses notification if the commenter is the thread owner.
     *
     * @param threadId The ID of the thread.
     * @param commentData The data of the comment that triggered this notification.
     */
    override suspend fun sendCommentNotification(threadId: String, commentData: CommentData) {
        withContext(Dispatchers.IO) {
            try {
                val threadSnapshot = threadRef.child(threadId).get().await()
                val threadData = threadSnapshot.getValue(PostData::class.java) ?: return@withContext

                val threadOwnerId = threadData.uid

                if (commentData.userId == threadOwnerId) {
                    Log.d("Notification", "User commented on own thread, no notification.")
                    return@withContext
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
                }
            } catch (e: Exception) {
                Log.e("InteractionRepo", "Error sending comment notification: ${e.message}")
            }
        }
    }

    /**
     * Resolves the thread owner and sends them a notification when someone likes their thread.
     * Bypasses notification if the liker is the thread owner.
     *
     * @param threadId The ID of the thread being liked.
     * @param likerUserId The ID of the user who performed the like action.
     */
    override suspend fun sendLikeNotification(threadId: String, likerUserId: String) {
        withContext(Dispatchers.IO) {
            try {
                val threadSnapshot = threadRef.child(threadId).get().await()
                val threadData = threadSnapshot.getValue(PostData::class.java) ?: return@withContext
                val threadOwnerId = threadData.uid

                if (likerUserId == threadOwnerId) return@withContext

                val likerUserSnapshot = userRef.child(likerUserId).get().await()
                val likerUsername =
                    likerUserSnapshot.getValue(User::class.java)?.userName ?: "Someone"

                val threadOwnerUserSnapshot = userRef.child(threadOwnerId!!).get().await()
                val threadOwnerPlayerId =
                    threadOwnerUserSnapshot.getValue(User::class.java)?.oneSignalId

                if (threadOwnerPlayerId != null) {
                    notificationHelper.sendNotification(
                        title = "Liked thread",
                        message = "$likerUsername liked your thread",
                        threadOwnerPlayerId
                    )
                }
            } catch (e: Exception) {
                Log.e("InteractionRepo", "Error sending like notification: ${e.message}")
            }
        }
    }
}
