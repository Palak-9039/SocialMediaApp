package com.example.finalproject.domain.Repository

import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.model.CommentData
import kotlinx.coroutines.flow.Flow

interface InteractionRepository {
    suspend fun toggleLike(threadId: String): Resource<Unit> // to like or unlike a post
    suspend fun addComment(threadId: String, commentText: String): Resource<Unit> // For posting comment on a post
    fun fetchComments(threadId: String): Flow<Resource<List<CommentData>>> // For fetching the comments of a post
    suspend fun sendCommentNotification(threadId: String, commentData: CommentData)
    suspend fun sendLikeNotification(threadId: String, likerUserId: String)
}