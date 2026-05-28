package com.example.storyscape.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.storyscape.R
import com.example.storyscape.databinding.ActivityStoryDetailsBinding
import com.example.storyscape.network.ApiClient
import com.example.storyscape.network.StoryDetailsResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class StoryDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStoryDetailsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStoryDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val storyId = intent.getStringExtra("STORY_ID") ?: "crystal_cave"

        // 1. Initial local preset binding for quick rendering
        bindPresetDetails(storyId)

        // 2. Dynamic fetch from PostgreSQL backend
        loadDynamicDetails(storyId)

        setupListeners(storyId)
    }

    private fun bindPresetDetails(storyId: String) {
        val title = when (storyId) {
            "dino_valley" -> "Dino Valley Run"
            "cosmic_reef" -> "Cosmic Reef Exploration"
            "lost_phoenix" -> "The Lost Phoenix"
            "galaxy_quest" -> "Galaxy Quest Run"
            else -> "The Crystal Cave"
        }

        val description = when (storyId) {
            "dino_valley" -> "Race through the primeval jungle away from a startled T-Rex. Explore prehistoric environments in AR."
            "cosmic_reef" -> "Dive under the waves of a bioluminescent ocean reef on an alien world to uncover deep sea mysteries."
            "lost_phoenix" -> "Scale the fiery heights of mount volcanic peak to help a legendary fire bird recover its stolen crest."
            "galaxy_quest" -> "Navigate an asteroid belt in your stellar starfighter. Match symbols to solve cockpit navigation panels."
            else -> "Find hidden ancient gems inside the glowing crystal cave and solve the luminescent runes."
        }

        val category = when (storyId) {
            "dino_valley" -> "Adventure"
            "cosmic_reef" -> "Adventure"
            "lost_phoenix" -> "Animals"
            "galaxy_quest" -> "Space"
            else -> "Fantasy"
        }

        val coverRes = when (storyId) {
            "dino_valley" -> R.drawable.bg_story_cover_dino
            "cosmic_reef" -> R.drawable.bg_story_cover_reef
            "lost_phoenix" -> R.drawable.bg_story_cover_phoenix
            "galaxy_quest" -> R.drawable.bg_story_cover_galaxy
            else -> R.drawable.img_crystal_cave_hero
        }

        val duration = when (storyId) {
            "dino_valley" -> "25 min"
            "cosmic_reef" -> "20 min"
            "lost_phoenix" -> "10 min"
            "galaxy_quest" -> "30 min"
            else -> "15 min"
        }

        val difficulty = when (storyId) {
            "dino_valley" -> "Hard"
            "cosmic_reef" -> "Medium"
            "lost_phoenix" -> "Easy"
            "galaxy_quest" -> "Hard"
            else -> "Easy"
        }

        val xp = when (storyId) {
            "dino_valley" -> "400 XP"
            "cosmic_reef" -> "300 XP"
            "lost_phoenix" -> "250 XP"
            "galaxy_quest" -> "500 XP"
            else -> "200 XP"
        }

        binding.tvStoryTitle.text = title
        binding.tvStoryDesc.text = description
        binding.tvStoryCategory.text = "✨  $category"
        binding.ivStoryHero.setImageResource(coverRes)
        binding.tvStoryDuration.text = duration
        binding.tvStoryDifficulty.text = difficulty
        binding.tvStoryXp.text = xp
    }

    private fun loadDynamicDetails(storyId: String) {
        ApiClient.apiService.getStoryDetails(storyId).enqueue(object : Callback<StoryDetailsResponse> {
            override fun onResponse(call: Call<StoryDetailsResponse>, response: Response<StoryDetailsResponse>) {
                val body = response.body()
                if (response.isSuccessful && body != null && body.success) {
                    val story = body.story
                    runOnUiThread {
                        binding.tvStoryTitle.text = story.title
                        binding.tvStoryDesc.text = story.description
                        binding.tvStoryCategory.text = "✨  ${story.category}"
                        binding.tvStoryDuration.text = story.duration
                        binding.tvStoryDifficulty.text = story.difficulty
                        binding.tvStoryXp.text = "${story.xpReward} XP"

                        val resId = if (!story.coverImageRes.isNullOrEmpty()) {
                            resources.getIdentifier(story.coverImageRes, "drawable", packageName)
                        } else {
                            0
                        }
                        if (resId != 0) {
                            binding.ivStoryHero.setImageResource(resId)
                        }
                    }
                }
            }

            override fun onFailure(call: Call<StoryDetailsResponse>, t: Throwable) {
                t.printStackTrace()
            }
        })
    }

    private fun setupListeners(storyId: String) {

        // ── Back Button ───────────────────────────────────
        binding.btnBack.setOnClickListener {
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        // ── Share Button ──────────────────────────────────
        binding.btnShare.setOnClickListener {
            Toast.makeText(this, "Share story – coming soon!", Toast.LENGTH_SHORT).show()
        }

        // ── Start Story → Navigate to Interactive Story ──
        binding.btnStartStory.setOnClickListener {
            val intent = Intent(this, InteractiveStoryActivity::class.java).apply {
                putExtra("STORY_ID", storyId)
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }
}
