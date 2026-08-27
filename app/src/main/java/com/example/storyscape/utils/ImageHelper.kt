package com.example.storyscape.utils

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.ImageView
import com.example.storyscape.R
import java.io.File
import java.io.FileOutputStream

object ImageHelper {

    private const val PROFILE_AVATAR_FILE_NAME = "profile_avatar.jpg"

    private fun avatarFile(context: Context): File = File(context.filesDir, PROFILE_AVATAR_FILE_NAME)

    fun saveAvatarFromUri(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                FileOutputStream(avatarFile(context)).use { outputStream ->
                    inputStream.copyTo(outputStream)
                    outputStream.flush()
                }
            } != null
        } catch (_: Exception) {
            false
        }
    }

    fun loadAvatar(context: Context, imageView: ImageView, placeholderRes: Int = R.drawable.img_alex_profile) {
        val file = avatarFile(context)
        if (file.exists() && file.length() > 0L) {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            if (bitmap != null) {
                imageView.setImageBitmap(bitmap)
                imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                imageView.setPadding(0, 0, 0, 0)
                return
            }
        }

        imageView.setImageResource(placeholderRes)
        imageView.scaleType = ImageView.ScaleType.CENTER_CROP
        if (placeholderRes == R.drawable.ic_user) {
            val padding = (12 * context.resources.displayMetrics.density).toInt()
            imageView.setPadding(padding, padding, padding, padding)
        } else {
            imageView.setPadding(0, 0, 0, 0)
        }
    }

    fun getAvatarBase64(context: Context): String? {
        val file = avatarFile(context)
        if (!file.exists() || file.length() == 0L) return null
        return try {
            val bytes = file.readBytes()
            android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun downloadAndCacheAvatar(context: Context, url: String, callback: (Boolean) -> Unit = {}) {
        val fullUrl = if (url.startsWith("/uploads/")) {
            "http://10.134.179.203:5000$url"
        } else {
            url
        }

        if (!fullUrl.startsWith("http://") && !fullUrl.startsWith("https://")) {
            callback(false)
            return
        }

        Thread {
            try {
                val conn = java.net.URL(fullUrl).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.requestMethod = "GET"
                conn.doInput = true
                conn.connect()

                if (conn.responseCode == java.net.HttpURLConnection.HTTP_OK) {
                    conn.inputStream.use { inputStream ->
                        FileOutputStream(avatarFile(context)).use { outputStream ->
                            inputStream.copyTo(outputStream)
                            outputStream.flush()
                        }
                    }
                    callback(true)
                } else {
                    callback(false)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false)
            }
        }.start()
    }
}