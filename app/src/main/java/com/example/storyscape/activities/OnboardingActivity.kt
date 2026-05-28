package com.example.storyscape.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.viewpager2.widget.ViewPager2
import com.example.storyscape.activities.LoginActivity
import com.example.storyscape.R
import com.example.storyscape.adapters.OnboardingAdapter
import com.example.storyscape.databinding.ActivityOnboardingBinding
import com.example.storyscape.models.OnboardingItem

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private lateinit var adapter: OnboardingAdapter
    private val onboardingItems = mutableListOf<OnboardingItem>()

    // Camera Permission Launcher
    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Toast.makeText(this, "Camera permission granted!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                this,
                "Camera access denied. You can still scan pages manually inside the app.",
                Toast.LENGTH_LONG
            ).show()
        }
        // Swipe to next page after requesting permission
        binding.viewPager.currentItem = 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupData()
        setupViewPager()
        setupIndicators()
        setupListeners()
    }

    private fun setupData() {
        onboardingItems.add(
            OnboardingItem(
                imageResId = R.drawable.img_onboarding_scan,
                title = "Scan to Experience",
                subtitle = "Point your camera at supported storybooks to bring characters to life.",
                buttonText = "Allow Camera Access",
                isCameraPermissionPage = true
            )
        )
        onboardingItems.add(
            OnboardingItem(
                imageResId = R.drawable.img_onboarding_reading,
                title = "Discover Immersive Reading",
                subtitle = "Bring your favorite stories to life using interactive AR technology.",
                buttonText = "Continue"
            )
        )
        onboardingItems.add(
            OnboardingItem(
                imageResId = R.drawable.img_onboarding_rewards,
                title = "Earn Rewards & Complete Quizzes",
                subtitle = "Unlock badges, gain XP, and track your reading journey.",
                buttonText = "Get Started"
            )
        )
    }

    private fun setupViewPager() {
        adapter = OnboardingAdapter(onboardingItems)
        binding.viewPager.adapter = adapter

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                setCurrentIndicator(position)
                updateButton(position)
                
                // Hide Skip button on the last page
                if (position == onboardingItems.size - 1) {
                    binding.btnSkip.visibility = View.INVISIBLE
                } else {
                    binding.btnSkip.visibility = View.VISIBLE
                }
            }
        })
    }

    private fun setupIndicators() {
        val indicators = arrayOfNulls<ImageView>(onboardingItems.size)
        val layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(8, 0, 8, 0)
        }

        for (i in indicators.indices) {
            indicators[i] = ImageView(applicationContext)
            indicators[i]?.setImageDrawable(
                ContextCompat.getDrawable(
                    applicationContext,
                    R.drawable.bg_indicator_inactive
                )
            )
            indicators[i]?.layoutParams = layoutParams
            binding.layoutIndicators.addView(indicators[i])
        }
        setCurrentIndicator(0)
    }

    private fun setCurrentIndicator(index: Int) {
        val childCount = binding.layoutIndicators.childCount
        for (i in 0 until childCount) {
            val imageView = binding.layoutIndicators.getChildAt(i) as ImageView
            if (i == index) {
                imageView.setImageDrawable(
                    ContextCompat.getDrawable(
                        applicationContext,
                        R.drawable.bg_indicator_active
                    )
                )
            } else {
                imageView.setImageDrawable(
                    ContextCompat.getDrawable(
                        applicationContext,
                        R.drawable.bg_indicator_inactive
                    )
                )
            }
        }
    }

    private fun updateButton(position: Int) {
        val item = onboardingItems[position]
        binding.btnAction.text = item.buttonText

        if (item.isCameraPermissionPage) {
            // Set Camera Icon
            binding.btnAction.setIconResource(R.drawable.ic_camera)
        } else {
            // Clear Icon
            binding.btnAction.icon = null
        }
    }

    private fun setupListeners() {
        binding.btnSkip.setOnClickListener {
            navigateToMain()
        }

        binding.btnAction.setOnClickListener {
            val currentPos = binding.viewPager.currentItem
            val item = onboardingItems[currentPos]

            when {
                item.isCameraPermissionPage -> {
                    handleCameraPermission()
                }
                currentPos < onboardingItems.size - 1 -> {
                    // Slide to next page
                    binding.viewPager.currentItem = currentPos + 1
                }
                else -> {
                    // Last page: complete onboarding
                    navigateToMain()
                }
            }
        }
    }

    private fun handleCameraPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            // Already has permission, go to next page
            binding.viewPager.currentItem = 1
        } else {
            // Request permission
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun navigateToMain() {
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
