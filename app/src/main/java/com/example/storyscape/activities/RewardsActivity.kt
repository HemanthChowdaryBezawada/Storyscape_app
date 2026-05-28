package com.example.storyscape.activities

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.storyscape.R
import com.example.storyscape.databinding.ActivityRewardsBinding
import com.example.storyscape.network.ApiClient
import com.example.storyscape.network.StoriesResponse
import com.example.storyscape.network.UserProfileResponse
import com.example.storyscape.network.StoryDto
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Calendar

class RewardsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRewardsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRewardsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        loadRewardsData()
    }

    private fun loadRewardsData() {
        // Step 1: Fetch profile statistics (XP, badges, streaks)
        ApiClient.getOrRefreshToken(false) { token ->
            ApiClient.apiService.getUserProfile().enqueue(object : Callback<UserProfileResponse> {
                override fun onResponse(
                    call: Call<UserProfileResponse>,
                    response: Response<UserProfileResponse>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        val profile = response.body()!!.profile
                        runOnUiThread {
                            bindProfileData(profile.xp, profile.streak, profile.badges)
                        }
                    } else {
                        Toast.makeText(this@RewardsActivity, "Failed to sync rewards profile", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<UserProfileResponse>, t: Throwable) {
                    Toast.makeText(this@RewardsActivity, "Connection error: offline rewards", Toast.LENGTH_SHORT).show()
                }
            })

            // Step 2: Fetch completed stories
            ApiClient.apiService.getStories().enqueue(object : Callback<StoriesResponse> {
                override fun onResponse(
                    call: Call<StoriesResponse>,
                    response: Response<StoriesResponse>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        val storiesList = response.body()!!.stories ?: emptyList()
                        val completedStories = storiesList.filter { it.progressPercent == 100 }
                        runOnUiThread {
                            bindCompletedStories(completedStories)
                        }
                    }
                }

                override fun onFailure(call: Call<StoriesResponse>, t: Throwable) {
                    // Fail silently or keep mock state clean
                }
            })
        }
    }

    private fun bindProfileData(xp: Int, streak: Int, badges: List<String>) {
        // 1. XP count display
        binding.tvHeaderXp.text = "$xp XP"

        // 2. Compute Level boundaries dynamically:
        // Level = (xp / 1000) + 1
        // Progress = (xp % 1000) / 10 (percentage)
        // XP to next level = 1000 - (xp % 1000)
        val currentLevel = (xp / 1000) + 1
        val progressPercentage = (xp % 1000) / 10
        val xpNeeded = 1000 - (xp % 1000)

        binding.tvLevelNumber.text = currentLevel.toString()
        binding.progressCircular.progress = progressPercentage
        binding.tvXpNeeded.text = "$xpNeeded XP to Level ${currentLevel + 1}"

        // Set dynamic Level Title based on current Rank
        binding.tvLevelTitle.text = when {
            currentLevel <= 1 -> "Novice"
            currentLevel <= 3 -> "Apprentice"
            currentLevel <= 5 -> "Explorer"
            currentLevel <= 7 -> "Scholar"
            else -> "Dragon Master"
        }

        // 3. Bind badge locking/unlocking styles
        val unlockedBadges = badges.map { it.lowercase() }
        bindBadge("bookworm", unlockedBadges.contains("bookworm"), R.drawable.ic_bookworm)
        bindBadge("voyager", unlockedBadges.contains("voyager"), R.drawable.ic_voyager)
        bindBadge("dragon_master", unlockedBadges.contains("dragon_master"), R.drawable.img_dragon_master_badge)

        // 4. Highlight Streak bubbles based on user's streak and today's day of the week
        binding.tvStreakCount.text = "$streak DAY STREAK"
        bindWeeklyStreakBubbles(streak)
    }

    private fun bindBadge(badgeId: String, isUnlocked: Boolean, badgeDrawableResId: Int) {
        val layout = when (badgeId) {
            "bookworm" -> binding.llBadgeBookworm
            "voyager" -> binding.llBadgeVoyager
            "dragon_master" -> binding.llBadgeDragonMaster
            else -> return
        }

        val imageView = when (badgeId) {
            "bookworm" -> binding.ivBadgeBookworm
            "voyager" -> binding.ivBadgeVoyager
            "dragon_master" -> binding.ivBadgeDragonMaster
            else -> return
        }

        val textView = when (badgeId) {
            "bookworm" -> binding.tvBadgeBookworm
            "voyager" -> binding.tvBadgeVoyager
            "dragon_master" -> binding.tvBadgeDragonMaster
            else -> return
        }

        if (isUnlocked) {
            layout.alpha = 1.0f
            imageView.setImageResource(badgeDrawableResId)
            imageView.imageTintList = null // Clear any lock tints
            textView.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
            textView.setTypeface(null, android.graphics.Typeface.BOLD)
        } else {
            layout.alpha = 0.4f
            imageView.setImageResource(R.drawable.ic_lock)
            imageView.setColorFilter(ContextCompat.getColor(this, R.color.text_secondary))
            textView.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            textView.setTypeface(null, android.graphics.Typeface.NORMAL)
        }
    }

    private fun bindWeeklyStreakBubbles(streakCount: Int) {
        val calendar = Calendar.getInstance()
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)

        // Map Calendar day of week to our index: Mon=0, Tue=1, ..., Sun=6
        val currentDayIndex = when (dayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }

        val weekBubbles = listOf(
            Pair(binding.flStreakMon, binding.tvStreakMon),
            Pair(binding.flStreakTue, binding.tvStreakTue),
            Pair(binding.flStreakWed, binding.tvStreakWed),
            Pair(binding.flStreakThu, binding.tvStreakThu),
            Pair(binding.flStreakFri, binding.tvStreakFri),
            Pair(binding.flStreakSat, binding.tvStreakSat),
            Pair(binding.flStreakSun, binding.tvStreakSun)
        )

        for (d in 0..6) {
            val (frameLayout, textView) = weekBubbles[d]
            // Bubble should be checked if the day is today or in the past, and it is within the streak active range
            val isChecked = (d <= currentDayIndex) && (currentDayIndex - d < streakCount)

            if (isChecked) {
                frameLayout.setBackgroundResource(R.drawable.bg_streak_day_checked)
                textView.setTextColor(ContextCompat.getColor(this, R.color.accent_blue))
                textView.setTypeface(null, android.graphics.Typeface.BOLD)
            } else {
                frameLayout.setBackgroundResource(R.drawable.bg_streak_day_unchecked)
                textView.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
                textView.setTypeface(null, android.graphics.Typeface.NORMAL)
            }
        }
    }

    private fun bindCompletedStories(completedStories: List<StoryDto>) {
        binding.llCompletedStoriesContainer.removeAllViews()

        if (completedStories.isEmpty()) {
            binding.tvNoCompletedStories.visibility = View.VISIBLE
            binding.llCompletedStoriesContainer.visibility = View.GONE
        } else {
            binding.tvNoCompletedStories.visibility = View.GONE
            binding.llCompletedStoriesContainer.visibility = View.VISIBLE

            val inflater = LayoutInflater.from(this)
            for (story in completedStories) {
                val cardView = inflater.inflate(R.layout.item_completed_story, binding.llCompletedStoriesContainer, false)

                val tvTitle = cardView.findViewById<TextView>(R.id.tv_story_title)
                val tvXp = cardView.findViewById<TextView>(R.id.tv_story_xp)
                val ivThumb = cardView.findViewById<ImageView>(R.id.iv_story_thumbnail)

                tvTitle.text = story.title
                tvXp.text = "+${story.xpReward} XP"

                // Resolve cover image resource dynamically
                val coverRes = if (!story.coverImageRes.isNullOrEmpty()) {
                    val resId = resources.getIdentifier(story.coverImageRes, "drawable", packageName)
                    if (resId != 0) resId else R.drawable.img_crystal_cave_hero
                } else {
                    R.drawable.img_crystal_cave_hero
                }
                ivThumb.setImageResource(coverRes)

                // Navigate to story details on clicking completed story
                cardView.setOnClickListener {
                    val intent = Intent(this, StoryDetailsActivity::class.java).apply {
                        putExtra("STORY_ID", story.id)
                    }
                    startActivity(intent)
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                }

                binding.llCompletedStoriesContainer.addView(cardView)
            }
        }
    }

    private fun setupListeners() {
        // Bottom Navigation click handlers
        binding.navDiscover.setOnClickListener {
            val intent = Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }

        binding.navScan.setOnClickListener {
            val intent = Intent(this, ARScanActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }

        binding.navStories.setOnClickListener {
            val intent = Intent(this, StoriesActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }

        binding.navRewards.setOnClickListener {
            Toast.makeText(this, "Already on Rewards", Toast.LENGTH_SHORT).show()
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
}
