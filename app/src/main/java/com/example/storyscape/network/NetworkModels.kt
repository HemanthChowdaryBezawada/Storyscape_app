package com.example.storyscape.network

// ===== User Profile DTOs =====

data class UserDto(
    val id: String,
    val email: String,
    val display_name: String?,
    val username: String?,
    val avatar_url: String?,
    val bio: String?,
    val favorite_genre: String?,
    val xp: Int,
    val streak: Int
)

data class UserProfile(
    val id: String,
    val email: String,
    val displayName: String?,
    val username: String?,
    val avatarUrl: String?,
    val bio: String?,
    val favoriteGenre: String?,
    val xp: Int,
    val streak: Int,
    val completedStoriesCount: Int,
    val badges: List<String>
)

data class UserSyncResponse(
    val success: Boolean,
    val message: String,
    val user: UserDto
)

data class UserProfileResponse(
    val success: Boolean,
    val profile: UserProfile
)

data class UpdateProfileRequest(
    val displayName: String?,
    val username: String?,
    val bio: String?,
    val avatarUrl: String?,
    val email: String?,
    val favoriteGenre: String?,
    val base64Avatar: String? = null
)

data class UpdateProfileResponse(
    val success: Boolean,
    val message: String,
    val user: UserDto
)

// ===== Story DTOs =====

data class StoryDto(
    val id: String,
    val title: String,
    val description: String,
    val duration: String,
    val xpReward: Int,
    val difficulty: String,
    val category: String,
    val coverImageRes: String?,
    val progressPercent: Int,
    val dialogues: String? = null,
    val quiz: String? = null
)

data class StoriesResponse(
    val success: Boolean,
    val stories: List<StoryDto>
)

data class StoryProgressRequest(
    val progressPercent: Int
)

data class ProgressDto(
    val user_id: String,
    val story_id: String,
    val progress_percent: Int
)

data class StoryProgressResponse(
    val success: Boolean,
    val message: String,
    val progress: ProgressDto,
    val unlockedBadge: String?
)

// ===== Quiz DTOs =====

data class QuizSubmitRequest(
    val storyId: String,
    val score: Int,
    val totalQuestions: Int
)

data class QuizSubmitResponse(
    val success: Boolean,
    val message: String,
    val xpEarned: Int,
    val totalXp: Int,
    val badgeUnlocked: String?
)

// ===== Settings DTOs =====

data class SettingsDto(
    val darkMode: Boolean,
    val narration: Boolean,
    val soundEffects: Boolean,
    val language: String
)

data class SettingsResponse(
    val success: Boolean,
    val settings: SettingsDto
)

data class UpdateSettingsRequest(
    val darkMode: Boolean?,
    val narration: Boolean?,
    val soundEffects: Boolean?,
    val language: String?
)

data class UpdateSettingsResponse(
    val success: Boolean,
    val message: String,
    val settings: SettingsDto
)

// ===== AI Image Analysis DTOs =====

data class AnalyzeImageRequest(
    val base64Image: String
)

data class AnalyzeImageResponse(
    val success: Boolean,
    val matchedStoryId: String,
    val keywords: List<String>,
    val message: String,
    val title: String? = null,
    val category: String? = null,
    val coverImageRes: String? = null,
    val description: String? = null
)

data class StoryDetailsResponse(
    val success: Boolean,
    val story: StoryDto
)

