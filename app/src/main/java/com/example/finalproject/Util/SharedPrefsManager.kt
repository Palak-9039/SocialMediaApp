package com.example.finalproject.Util

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SharedPrefsManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    // We initialize this ONCE. Every function below uses this 'pref'.
    private val pref = context.getSharedPreferences("users", Context.MODE_PRIVATE)

    companion object {
        private const val ACKNOWLEDGED_NOTIFICATIONS_KEY = "acknowledgedNotifications"
    }

    fun storeData(name: String, userName: String, email: String, uid: String, imageUrl: String?) {
        pref.edit().apply {
            putString("name", name)
            putString("userName", userName)
            putString("email", email)
            putString("uid", uid)
            putString("imageUrl", imageUrl)
        }.apply()
    }

    fun saveName(name: String) = pref.edit().putString("name", name).apply()
    fun saveImage(imageUrl: String) = pref.edit().putString("imageUrl", imageUrl).apply()
    fun saveUsername(username: String) = pref.edit().putString("userName", username).apply()

    fun markNotificationAcknowledged(threadId: String) {
        val acknowledgedNotifications = getAcknowledgedNotifications().toMutableSet()
        acknowledgedNotifications.add(threadId)
        pref.edit().putStringSet(ACKNOWLEDGED_NOTIFICATIONS_KEY, acknowledgedNotifications).apply()
    }

    fun isNotificationAcknowledged(threadId: String): Boolean {
        return getAcknowledgedNotifications().contains(threadId)
    }

    private fun getAcknowledgedNotifications(): Set<String> {
        return pref.getStringSet(ACKNOWLEDGED_NOTIFICATIONS_KEY, emptySet()) ?: emptySet()
    }

    fun saveLastNotifiedTimestamp(timestamp: String) {
        pref.edit().putString("lastNotifiedThreadTimestamp", timestamp).apply()
    }

    fun getLastNotifiedTimestamp(): String = pref.getString("lastNotifiedThreadTimestamp", "") ?: ""

    fun getName(): String = pref.getString("name", "") ?: ""
    fun getUserName(): String = pref.getString("userName", "") ?: ""
    fun getEmail(): String = pref.getString("email", "") ?: ""
    fun getImage(): String = pref.getString("imageUrl", "") ?: ""
    fun getUid(): String = pref.getString("uid","") ?: ""

    fun clearAll(){
        pref.edit().clear().apply()
    }
}