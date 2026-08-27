package com.example.storyscape.network

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
object ApiClient {
    private val BASE_URL: String by lazy {
        if (isEmulator()) {
            "http://10.0.2.2:5000/api/"
        } else {
            "http://10.229.106.203:5000/api/"
        }
    }

    private fun isEmulator(): Boolean {
        val fingerprint = android.os.Build.FINGERPRINT
        val model = android.os.Build.MODEL
        val manufacturer = android.os.Build.MANUFACTURER
        val brand = android.os.Build.BRAND
        val device = android.os.Build.DEVICE
        val product = android.os.Build.PRODUCT
        val hardware = android.os.Build.HARDWARE
        
        return fingerprint.startsWith("generic")
                || fingerprint.startsWith("unknown")
                || model.contains("google_sdk")
                || model.contains("Emulator")
                || model.contains("Android SDK built for x86")
                || manufacturer.contains("Genymotion")
                || (brand.startsWith("generic") && device.startsWith("generic"))
                || "google_sdk" == product
                || hardware.contains("goldfish")
                || hardware.contains("ranchu")
    }

    // In-memory bypass parameters for quick university demos
    var devBypassToken: String? = null
    var customMockUid: String? = null

    @Volatile
    var authToken: String? = null

    fun getOrRefreshToken(forceRefresh: Boolean = false, callback: (String?) -> Unit) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            callback(null)
            return
        }
        currentUser.getIdToken(forceRefresh)
            .addOnSuccessListener { result ->
                authToken = result.token
                callback(result.token)
            }
            .addOnFailureListener { e ->
                e.printStackTrace()
                callback(null)
            }
    }

    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val requestBuilder = originalRequest.newBuilder()

        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            val token = authToken
            if (token != null) {
                requestBuilder.addHeader("Authorization", "Bearer $token")
                requestBuilder.addHeader("x-dev-bypass", "true")
            } else {
                try {
                    // Safe synchronous fetch with a quick 1-second timeout to prevent deadlocks
                    val tokenTask = currentUser.getIdToken(false)
                    val result = Tasks.await(tokenTask, 1, TimeUnit.SECONDS)
                    val fetchedToken = result.token
                    if (fetchedToken != null) {
                        authToken = fetchedToken
                        requestBuilder.addHeader("Authorization", "Bearer $fetchedToken")
                    } else {
                        requestBuilder.addHeader("Authorization", "Bearer mock-token-alex-123")
                        requestBuilder.addHeader("x-dev-bypass", "true")
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    // Fail-safe developer fallback header
                    requestBuilder.addHeader("Authorization", "Bearer mock-token-alex-123")
                    requestBuilder.addHeader("x-dev-bypass", "true")
                }
            }
        } else {
            // Default mock authentication for developer testing
            val token = devBypassToken ?: "mock-token-alex-123"
            val mockUid = customMockUid ?: "alex_mock_uid"
            requestBuilder.addHeader("Authorization", "Bearer $token")
            requestBuilder.addHeader("x-dev-bypass", "true")
            requestBuilder.addHeader("x-mock-user-id", mockUid)
            requestBuilder.addHeader("x-mock-user-email", "alex.explorer@storyscape.com")
        }

        chain.proceed(requestBuilder.build())
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val apiService: StoryScapeApiService = retrofit.create(StoryScapeApiService::class.java)
}
