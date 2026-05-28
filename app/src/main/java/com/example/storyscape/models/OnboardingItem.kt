package com.example.storyscape.models

data class OnboardingItem(
    val imageResId: Int,
    val title: String,
    val subtitle: String,
    val buttonText: String,
    val isCameraPermissionPage: Boolean = false
)
