package com.example.finalproject.presentation.ViewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.Repository.PostRepository
import com.example.finalproject.domain.model.PostData
import com.example.finalproject.domain.model.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel responsible for managing the home feed UI state.
 *
 * @property postRepository Repository for fetching post feed data.
 */
@HiltViewModel
class  HomeViewModel @Inject constructor(
    private val postRepository: PostRepository
) : ViewModel() {

    private val _feedState = MutableStateFlow<Resource<List<Pair<PostData, User>>>>(Resource.Loading())
    /**
     * StateFlow representing the home feed containing posts paired with their author info.
     */
    val feedState: StateFlow<Resource<List<Pair<PostData, User>>>> = _feedState.asStateFlow()

    private var feedJob: Job? = null

    init {
        loadHomeFeed()
    }

    /**
     * Loads the real-time home feed from the repository.
     */
    fun loadHomeFeed() {
        feedJob?.cancel()
        feedJob = viewModelScope.launch {
            postRepository.fetchHomeFeed().collect { resource ->
                _feedState.value = resource
            }
        }
    }

    /**
     * Triggers a manually initiated refresh of the feed.
     */
    fun refreshData() {
        loadHomeFeed()
    }
}
