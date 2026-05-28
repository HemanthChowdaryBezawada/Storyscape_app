package com.example.storyscape.models

data class QuizQuestion(
    val questionNumber: Int,
    val totalQuestions: Int,
    val title: String,
    val questionText: String,
    val characterImageResId: Int,
    val options: List<String>,
    val correctAnswerIndex: Int
)
