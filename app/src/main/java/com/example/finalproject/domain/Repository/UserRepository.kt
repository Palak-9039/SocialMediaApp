package com.example.finalproject.domain.Repository

import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for handling user-related data operations.
 */
interface UserRepository {
    /**
     * Retrieves the OneSignal player IDs for all followers of a user.
     */
    suspend fun getFollowerOneSignalIds(userId: String): Resource<List<String>>

    /**
     * Observes real-time updates for a specific user's data.
     */
    fun listenToUser(userId: String): Flow<Resource<User>>

    /**
     * Fetches a single user's data once.
     */
    suspend fun fetchUser(userId: String): Resource<User>

    /**
     * Performs a follow/unfollow action.
     */
    suspend fun followUser(targetUserId: String, currentUserId: String): Resource<Unit>

    /**
     * Fetches the list of follower IDs for a user.
     */
    fun getFollowers(userId: String): Flow<Resource<List<String>>>

    /**
     * Fetches the list of following IDs for a user.
     */
    fun getFollowing(userId: String): Flow<Resource<List<String>>>

    /**
     * Starts listening for new followers to trigger notifications.
     */
    suspend fun startNewFollowerNotificationService(userId: String)

    /**
     * Fetches all registered users for search/discovery.
     */
    fun fetchAllUsers(): Flow<Resource<List<User>>>
}
