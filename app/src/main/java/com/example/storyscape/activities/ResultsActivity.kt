package com.example.storyscape.activities

import android.content.Intent
import android.os.Bundle
import android.view.animation.AlphaAnimation
import android.view.animation.DecelerateInterpolator
import androidx.appcompat.app.AppCompatActivity
import com.example.storyscape.databinding.ActivityResultsBinding

class ResultsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResultsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResultsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Retrieve quiz performance
        val score = intent.getIntExtra("SCORE", 5)
        val totalQuestions = intent.getIntExtra("TOTAL_QUESTIONS", 5)

        // Display stats
        binding.tvResultsScore.text = "$score/$totalQuestions"

        // Calculate XP (+40 XP per correct answer, e.g. +200 XP max)
        val xpEarned = score * 40
        binding.tvResultsXp.text = "+$xpEarned"

        setupAnimations()
        setupListeners()
    }

    private fun setupAnimations() {
        // Subtle premium entry animations
        val fadeIn = AlphaAnimation(0.0f, 1.0f).apply {
            duration = 800
            interpolator = DecelerateInterpolator()
            fillAfter = true
        }

        binding.tvResultsScore.startAnimation(fadeIn)
        binding.tvResultsXp.startAnimation(fadeIn)
        binding.ivResultsBadge.startAnimation(fadeIn)
        binding.tvResultsBadgeName.startAnimation(fadeIn)
    }

    private fun setupListeners() {
        // Continue Button: Navigate back to Home clearing history stack
        binding.btnResultsContinue.setOnClickListener {
            val intent = Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        // If they click back, redirect cleanly back to Home to avoid trapping user
        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
