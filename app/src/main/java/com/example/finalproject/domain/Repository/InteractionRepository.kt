package com.example.finalproject.domain.Repository

import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.model.CommentData
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for handling user interactions such as likes and comments.
 */
interface InteractionRepository {
    /**
     * Toggles the like status of a thread for the current authenticated user.
     *
     * @param threadId The unique identifier of the thread to be liked or unliked.
     * @return A [Resource] indicating success or failure of the operation.
     */
    suspend fun toggleLike(threadId: String): Resource<Unit>

    /**
     * Posts a new comment on a specific thread.
     *
     * @param threadId The unique identifier of the thread to comment on.
     * @param commentText The text content of the comment.
     * @return A [Resource] indicating success or failure.
     */
    suspend fun addComment(threadId: String, commentText: String): Resource<Unit>

    /**
     * Retrieves a stream of comments for a specific thread, sorted by timestamp.
     *
     * @param threadId The unique identifier of the thread.
     * @return A [Flow] emitting the list of comments wrapped in a [Resource].
     */
    fun fetchComments(threadId: String): Flow<Resource<List<CommentData>>>

    /**
     * Sends a notification to the owner of a thread when a comment is posted.
     *
     * @param threadId The unique identifier of the thread.
     * @param commentData The data of the newly posted comment.
     */
    suspend fun sendCommentNotification(threadId: String, commentData: CommentData)

    /**
     * Sends a notification to the owner of a thread when it is liked.
     *
     * @param threadId The unique identifier of the thread.
     * @param likerUserId The unique identifier of the user who liked the thread.
     */
    suspend fun sendLikeNotification(threadId: String, likerUserId: String)
}
