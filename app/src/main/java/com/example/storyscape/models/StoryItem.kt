package com.example.storyscape.models

data class StoryItem(
    val id: String,
    val title: String,
    val description: String,
    val coverImage: Int,
    val duration: String,
    val xpReward: String,
    val difficulty: String,
    val category: String
)
