package com.example.storyscape.network

import retrofit2.Call
import retrofit2.http.*

interface StoryScapeApiService {
    
    @POST("users/sync")
    fun syncUser(): Call<UserSyncResponse>

    @GET("users/profile")
    fun getUserProfile(): Call<UserProfileResponse>

    @PUT("users/profile")
    fun updateUserProfile(@Body request: UpdateProfileRequest): Call<UpdateProfileResponse>

    @GET("stories")
    fun getStories(): Call<StoriesResponse>

    @POST("stories/{id}/progress")
    fun updateStoryProgress(
        @Path("id") storyId: String,
        @Body request: StoryProgressRequest
    ): Call<StoryProgressResponse>

    @POST("quizzes/submit")
    fun submitQuiz(@Body request: QuizSubmitRequest): Call<QuizSubmitResponse>

    @GET("settings")
    fun getSettings(): Call<SettingsResponse>

    @PUT("settings")
    fun updateSettings(@Body request: UpdateSettingsRequest): Call<UpdateSettingsResponse>

    @POST("stories/analyze")
    fun analyzeStoryPage(@Body request: AnalyzeImageRequest): Call<AnalyzeImageResponse>

    @GET("stories/{id}")
    fun getStoryDetails(@Path("id") storyId: String): Call<StoryDetailsResponse>
}

