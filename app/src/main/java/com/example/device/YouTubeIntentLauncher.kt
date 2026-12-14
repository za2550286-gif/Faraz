package com.example.device

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log

private const val TAG = "YouTubeLauncher"

object YouTubeIntentLauncher {

    private val VIDEO_ID_REGEX = Regex(
        "(?:youtu\\.be/|youtube\\.com/(?:watch\\?v=|shorts/|embed/|live/))([A-Za-z0-9_-]{11})"
    )

    fun extractVideoId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.matches(Regex("^[A-Za-z0-9_-]{11}$"))) {
            return trimmed
        }
        return VIDEO_ID_REGEX.find(trimmed)?.groupValues?.getOrNull(1)
    }

    fun isYouTubeAppInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo("com.google.android.youtube", PackageManager.GET_ACTIVITIES)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openYouTubeSearch(context: Context, query: String): Boolean {
        val encoded = Uri.encode(query.trim())
        val webUri = Uri.parse("https://www.youtube.com/results?search_query=$encoded")
        if (isYouTubeAppInstalled(context)) {
            val appIntent = Intent(Intent.ACTION_SEARCH).apply {
                setPackage("com.google.android.youtube")
                putExtra("query", query.trim())
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(appIntent)
                return true
            } catch (_: Exception) {
                // Fall through to web/deep link URI
            }
        }
        return launchViewUri(context, webUri)
    }

    fun openYouTubeVideo(context: Context, videoIdOrUrl: String): Boolean {
        val id = extractVideoId(videoIdOrUrl)
        if (id != null) {
            val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$id")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                if (appIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(appIntent)
                    return true
                }
            } catch (_: Exception) {
            }
            return launchViewUri(context, Uri.parse("https://www.youtube.com/watch?v=$id"))
        }
        val uri = if (videoIdOrUrl.startsWith("http")) {
            Uri.parse(videoIdOrUrl.trim())
        } else {
            Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(videoIdOrUrl.trim())}")
        }
        return launchViewUri(context, uri)
    }

    private fun launchViewUri(context: Context, uri: Uri): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open YouTube URI: $uri", e)
            false
        }
    }
}
