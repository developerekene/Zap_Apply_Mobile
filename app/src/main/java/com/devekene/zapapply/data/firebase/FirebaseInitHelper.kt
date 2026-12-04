package com.devekene.zapapply.data.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

private const val TAG = "FirebaseInitHelper"
private val initLock = Any()

fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
    val appContext = context.applicationContext ?: context
    synchronized(initLock) {
        val existing = runCatching { FirebaseApp.getApps(appContext) }.getOrDefault(emptyList())
        if (existing.isNotEmpty()) {
            return runCatching { FirebaseApp.getInstance() }.getOrElse { existing.firstOrNull() }
        }

        val fromResources = runCatching { FirebaseApp.initializeApp(appContext) }
            .onFailure { Log.w(TAG, "Default FirebaseApp.initializeApp failed: ${it.message}") }
            .getOrNull()
        if (fromResources != null) {
            return fromResources
        }

        val appId = resolveStringResource(appContext, "fallback_firebase_app_id")
        val apiKey = resolveStringResource(appContext, "fallback_firebase_api_key")
        val projectId = resolveStringResource(appContext, "fallback_firebase_project_id")
        val gcmSenderId = resolveStringResource(appContext, "fallback_firebase_gcm_sender_id")
        val storageBucket = resolveStringResource(appContext, "fallback_firebase_storage_bucket")

        if (appId.isNullOrBlank() || apiKey.isNullOrBlank() || projectId.isNullOrBlank()) {
            Log.e(TAG, "Fallback Firebase configuration resources are missing.")
            return null
        }

        val builder = FirebaseOptions.Builder()
            .setApplicationId(appId)
            .setApiKey(apiKey)
            .setProjectId(projectId)

        if (!gcmSenderId.isNullOrBlank()) {
            builder.setGcmSenderId(gcmSenderId)
        }
        if (!storageBucket.isNullOrBlank()) {
            builder.setStorageBucket(storageBucket)
        }

        return runCatching {
            val app = FirebaseApp.initializeApp(appContext, builder.build())
            Log.i(TAG, "Initialized default FirebaseApp via fallback FirebaseOptions.")
            app
        }.onFailure { err ->
            Log.e(TAG, "Failed to initialize FirebaseApp with fallback options", err)
        }.getOrNull()
    }
}

internal fun resolveStringResource(context: Context, resourceName: String): String? {
    return try {
        val resId = context.resources.getIdentifier(resourceName, "string", context.packageName)
        if (resId != 0) {
            context.getString(resId).trim().takeIf { it.isNotBlank() }
        } else {
            null
        }
    } catch (e: Exception) {
        Log.w(TAG, "Failed to resolve string resource $resourceName: ${e.message}")
        null
    }
}
