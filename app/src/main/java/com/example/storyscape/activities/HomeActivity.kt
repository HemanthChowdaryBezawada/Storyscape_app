package com.example.storyscape.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.storyscape.R
import com.example.storyscape.adapters.HomeStoryAdapter
import com.example.storyscape.databinding.ActivityHomeBinding
import com.example.storyscape.network.ApiClient
import com.example.storyscape.network.StoriesResponse
import com.example.storyscape.network.StoryDto
import com.example.storyscape.network.UserProfileResponse
import com.example.storyscape.utils.ImageHelper
import com.google.firebase.auth.FirebaseAuth
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private var backPressedTime = 0L
    private lateinit var homeStoryAdapter: HomeStoryAdapter
    private var allStoriesList = listOf<StoryDto>()
    private var currentCategory = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        renderUserHeader()
        setupRecyclerView()
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        renderUserHeader()
        loadProfileFromBackend()
        loadStoriesFromBackend()
    }

    private fun renderUserHeader(displayNameOverride: String? = null) {
        val name = displayNameOverride
            ?: run {
                val currentUser = FirebaseAuth.getInstance().currentUser
                currentUser?.displayName?.takeIf { it.isNotBlank() }?.split(" ")?.firstOrNull()
                    ?: currentUser?.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
                    ?: "Explorer"
            }
        binding.tvGreeting.text = "Hi, $name!"
        ImageHelper.loadAvatar(this, binding.ivAvatar, R.drawable.ic_user)
    }

    private fun setupRecyclerView() {
        homeStoryAdapter = HomeStoryAdapter(emptyList()) { story ->
            navigateToStoryDetails(story.id)
        }
        binding.rvHomeStories.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvHomeStories.adapter = homeStoryAdapter
    }

    private fun loadProfileFromBackend() {
        ApiClient.getOrRefreshToken(false) { token ->
            ApiClient.apiService.getUserProfile().enqueue(object : Callback<UserProfileResponse> {
                override fun onResponse(
                    call: Call<UserProfileResponse>,
                    response: Response<UserProfileResponse>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        val profile = response.body()!!.profile
                        runOnUiThread {
                            // Update greeting with the real name from the database
                            val firstName = profile.displayName
                                ?.takeIf { it.isNotBlank() }
                                ?.split(" ")?.firstOrNull()
                                ?: "Explorer"
                            renderUserHeader(firstName)
                            binding.tvXp.text = "${profile.xp ?: 0} XP"
                            binding.tvStreak.text = "${profile.streak ?: 1} DAY STREAK"
                        }

                        val avatar = profile.avatarUrl
                        if (!avatar.isNullOrEmpty() && avatar.startsWith("/uploads/")) {
                            ImageHelper.downloadAndCacheAvatar(this@HomeActivity, avatar) { success ->
                                if (success) {
                                    runOnUiThread {
                                        ImageHelper.loadAvatar(this@HomeActivity, binding.ivAvatar, R.drawable.ic_user)
                                    }
                                }
                            }
                        }
                    }
                }

                override fun onFailure(call: Call<UserProfileResponse>, t: Throwable) {
                    // Silently ignore, fallback is bound
                }
            })
        }
    }

    private fun loadStoriesFromBackend() {
        ApiClient.getOrRefreshToken(false) { token ->
            ApiClient.apiService.getStories().enqueue(object : Callback<StoriesResponse> {
                override fun onResponse(
                    call: Call<StoriesResponse>,
                    response: Response<StoriesResponse>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        allStoriesList = response.body()!!.stories ?: emptyList()
                        runOnUiThread {
                            // 1. Process "Continue Reading" section
                            val ongoingStory = allStoriesList.firstOrNull { it.progressPercent > 0 && it.progressPercent < 100 }
                            if (ongoingStory != null) {
                                binding.layoutOngoingProgress.visibility = View.VISIBLE
                                binding.layoutNoProgress.visibility = View.GONE
                                
                                binding.tvStoryTitle.text = ongoingStory.title
                                binding.progressReading.progress = ongoingStory.progressPercent
                                binding.tvProgressText.text = "${ongoingStory.progressPercent}% Complete"
                                
                                binding.btnResume.setOnClickListener {
                                    navigateToStoryDetails(ongoingStory.id)
                                }
                                binding.cardContinueReading.setOnClickListener {
                                    navigateToStoryDetails(ongoingStory.id)
                                }
                            } else {
                                binding.layoutOngoingProgress.visibility = View.GONE
                                binding.layoutNoProgress.visibility = View.VISIBLE
                                
                                binding.btnBrowseStories.setOnClickListener {
                                    val intent = Intent(this@HomeActivity, StoriesActivity::class.java)
                                    startActivity(intent)
                                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                                }
                                binding.cardContinueReading.setOnClickListener(null)
                            }
                            
                            // 2. Filter horizontal RecyclerView based on category chip
                            filterHomeStories(currentCategory)
                        }
                    }
                }

                override fun onFailure(call: Call<StoriesResponse>, t: Throwable) {
                    // Silently ignore
                }
            })
        }
    }

    private fun setupListeners() {
        // ── Scan Book Card ────────────────────────────────
        binding.cardScan.setOnClickListener { navigateToARScan() }
        binding.btnScanArrow.setOnClickListener { navigateToARScan() }

        // Category Chips Click Listeners
        binding.chipAll.setOnClickListener {
            selectCategoryChip(binding.chipAll, "All")
        }
        binding.chipFantasy.setOnClickListener {
            selectCategoryChip(binding.chipFantasy, "Fantasy")
        }
        binding.chipAdventure.setOnClickListener {
            selectCategoryChip(binding.chipAdventure, "Adventure")
        }
        binding.chipMystery.setOnClickListener {
            selectCategoryChip(binding.chipMystery, "Mystery")
        }

        // ── Bottom Navigation ─────────────────────────────
        binding.navDiscover.setOnClickListener {
            // Already on Discover
        }
        binding.navScan.setOnClickListener { navigateToARScan() }
        binding.navStories.setOnClickListener {
            val intent = Intent(this, StoriesActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }
        binding.navRewards.setOnClickListener {
            val intent = Intent(this, RewardsActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }
        binding.navProfile.setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }
    }

    private fun selectCategoryChip(selectedTextView: TextView, categoryName: String) {
        currentCategory = categoryName
        val chips = listOf(
            binding.chipAll,
            binding.chipFantasy,
            binding.chipAdventure,
            binding.chipMystery
        )

        for (textView in chips) {
            if (textView == selectedTextView) {
                textView.setBackgroundResource(R.drawable.bg_chip_selected)
                textView.setTextColor(resources.getColor(R.color.white, theme))
                textView.setTypeface(null, android.graphics.Typeface.BOLD)
            } else {
                textView.setBackgroundResource(R.drawable.bg_chip_category)
                textView.setTextColor(resources.getColor(R.color.text_secondary, theme))
                textView.setTypeface(null, android.graphics.Typeface.NORMAL)
            }
        }

        filterHomeStories(categoryName)
    }

    private fun filterHomeStories(categoryName: String) {
        val filteredList = if (categoryName == "All") {
            allStoriesList
        } else {
            allStoriesList.filter { it.category.equals(categoryName, ignoreCase = true) }
        }
        homeStoryAdapter.updateList(filteredList)
    }

    private fun navigateToARScan() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startActivity(Intent(this, ARScanActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        } else {
            Toast.makeText(
                this,
                "Camera permission needed for AR Scan. Enable it in App Settings.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun navigateToStoryDetails(storyId: String) {
        val intent = Intent(this, StoryDetailsActivity::class.java).apply {
            putExtra("STORY_ID", storyId)
        }
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val currentTime = System.currentTimeMillis()
        if (currentTime - backPressedTime < 2000) {
            super.onBackPressed()
        } else {
            backPressedTime = currentTime
            Toast.makeText(this, "Press back again to exit", Toast.LENGTH_SHORT).show()
        }
    }
}
