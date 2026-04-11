package com.example.finalproject.domain.Repository

import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.model.CommentData
import kotlinx.coroutines.flow.Flow

interface InteractionRepository {
    fun toggleLike(threadId: String, userId: String): Flow<Resource<Boolean>> // to like or unlike a post
    fun addComment(threadId: String, commentText: String): Flow<Resource<Boolean>> // For posting comment on a post
    fun fetchComments(threadId: String): Flow<Resource<List<CommentData>>> // For fetching the comments of a post
}