package com.example.finalproject.domain.Repository

import com.example.finalproject.Util.Resource

interface userReposotoryy {
    suspend fun getFollowerOneSignalIds(userId: String): Resource<List<String>>
}