package com.example.finalproject.di

import com.example.finalproject.data.remote.api.CloudinaryApi
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton


@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(): FirebaseDatabase = FirebaseDatabase.getInstance()

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    // Specific reference for threads
    @Provides
    @Singleton
    @ThreadsReference
    fun provideThreadsReference(db: FirebaseDatabase): DatabaseReference =
        db.getReference("threads")

    // Specific reference for users (Optional, but keeps things consistent)
    @Provides
    @Singleton
    @UsersReference
    fun provideUsersReference(db: FirebaseDatabase): DatabaseReference =
        db.getReference("users")

    @Provides
    @Singleton
    fun provideCloudinaryApi(): CloudinaryApi {
        return Retrofit.Builder()
            .baseUrl("https://api.cloudinary.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CloudinaryApi::class.java)
    }

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth {
        return FirebaseAuth.getInstance()
    }
}