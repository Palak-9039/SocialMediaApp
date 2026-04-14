package com.example.finalproject.di

import com.example.finalproject.data.repository.InteractionRepositoryImpl
import com.example.finalproject.data.repository.PostRepositoryImpl
import com.example.finalproject.data.repository.UserRepositoryImpl
import com.example.finalproject.domain.Repository.InteractionRepository
import com.example.finalproject.domain.Repository.PostRepository
import com.example.finalproject.domain.Repository.userReposotoryy
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindPostRepository(
        postRepositoryImpl: PostRepositoryImpl
    ): PostRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        userRepositoryImpl : UserRepositoryImpl
    ): userReposotoryy

    @Binds
    @Singleton
    abstract fun bindInteractionRepository(
        InteractionRepositoryImpl : InteractionRepositoryImpl
    ) : InteractionRepository
}