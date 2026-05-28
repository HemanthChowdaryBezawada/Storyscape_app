package com.example.storyscape.activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AlphaAnimation
import android.view.animation.AnimationSet
import android.view.animation.TranslateAnimation
import androidx.appcompat.app.AppCompatActivity
import com.example.storyscape.databinding.ActivitySplashBinding
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val splashDuration = 2800L // 2.8 seconds

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Use View Binding
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Start elements and loading bar animations
        startSplashAnimations()

        // Determine destination based on auth state
        val destination = if (FirebaseAuth.getInstance().currentUser != null) {
            HomeActivity::class.java
        } else {
            OnboardingActivity::class.java
        }

        // Transition to next screen after splash duration completes
        Handler(Looper.getMainLooper()).postDelayed({
            navigateNextScreen(destination)
        }, splashDuration)
    }

    private fun navigateNextScreen(destination: Class<out AppCompatActivity>) {
        startActivity(Intent(this, destination))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    private fun startSplashAnimations() {
        // Logo Animation (Fade in + Gentle lift)
        val logoAnimationSet = AnimationSet(true).apply {
            addAnimation(AlphaAnimation(0.0f, 1.0f).apply { duration = 1200 })
            addAnimation(TranslateAnimation(0f, 0f, 40f, 0f).apply { duration = 1200 })
        }
        binding.ivSplashLogo.startAnimation(logoAnimationSet)

        // Text Animation (Delayed Fade in + Gentle lift)
        val textAnimationSet = AnimationSet(true).apply {
            addAnimation(AlphaAnimation(0.0f, 1.0f).apply { 
                duration = 1000
                startOffset = 400
            })
            addAnimation(TranslateAnimation(0f, 0f, 25f, 0f).apply { 
                duration = 1000
                startOffset = 400
            })
        }
        binding.tvAppName.startAnimation(textAnimationSet)
        binding.tvTagline.startAnimation(textAnimationSet)

        // Animate the custom progress line
        val progressAnimator = android.animation.ObjectAnimator.ofInt(
            binding.splashProgress, "progress", 0, 100
        )
        progressAnimator.duration = 2400
        progressAnimator.start()
    }
}
