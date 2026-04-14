package com.example.finalproject.data.repository

import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.Repository.InteractionRepository
import com.example.finalproject.domain.model.CommentData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject

class InteractionRepositoryImpl @Inject constructor(
    private val db: FirebaseDatabase,
    private val auth: FirebaseAuth
) : InteractionRepository {

    private val threadRef = db.getReference("threads")

    override suspend fun toggleLike(threadId: String): Resource<Unit> = withContext(Dispatchers.IO) {
         try {
            val currentUserId = auth.currentUser?.uid ?: return@withContext Resource.Error("User not logged in")
            val ref = threadRef.child(threadId).child("likes")

             val result = ref.runTransaction(object : Transaction.Handler{
                 override fun doTransaction(mutableData: MutableData): Transaction.Result {
                     val likes = mutableData.value as? MutableMap<String, Boolean> ?: mutableMapOf()

                     if(likes.containsKey(currentUserId)){
                         likes.remove(currentUserId)
                     }else{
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
        }catch (e : Exception){
            Resource.Error(e.message ?: "Unknown Error")
        }
    }

    override fun addComment(threadId: String, commentText: String): Flow<Resource<Boolean>> {
        TODO("Not yet implemented")
    }

    override fun fetchComments(threadId: String): Flow<Resource<List<CommentData>>> {
        TODO("Not yet implemented")
    }
}