package com.example.storyscape.models

data class StorySequence(
    val sequenceNumber: Int,
    val totalSequences: Int,
    val characterName: String,
    val dialogueText: String,
    val backgroundImageResId: Int,
    val characterAvatarResId: Int
)
