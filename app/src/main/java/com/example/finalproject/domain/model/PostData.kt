package com.example.finalproject.domain.model

data class PostData(
    val uid:String?="",
    val imageUrl:String? = "",
    val caption:String = "",
    val timestamp:String= "",
    var threadId : String? = null,
    var likes : Map<String, Boolean> = emptyMap(),
    var comments : Map<String, CommentData> = emptyMap()
)
