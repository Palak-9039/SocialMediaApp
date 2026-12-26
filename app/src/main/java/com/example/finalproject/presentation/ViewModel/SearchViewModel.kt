package com.example.finalproject.presentation.ViewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.Repository.UserRepository
import com.example.finalproject.domain.model.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel responsible for user discovery and search state.
 *
 * @property userRepository Repository for accessing user directory data.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _usersState = MutableStateFlow<Resource<List<User>>>(Resource.Loading())
    /**
     * StateFlow containing the list of all registered users or search results.
     */
    val usersState: StateFlow<Resource<List<User>>> = _usersState.asStateFlow()

    init {
        fetchUsers()
    }

    /**
     * Streams all registered users from the repository.
     */
    fun fetchUsers() {
        viewModelScope.launch {
            userRepository.fetchAllUsers().collect { resource ->
                _usersState.value = resource
            }
        }
    }
}
