package com.example.storyscape.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.storyscape.R
import com.example.storyscape.adapters.StoryCardAdapter
import com.example.storyscape.databinding.ActivityStoriesBinding
import com.example.storyscape.network.ApiClient
import com.example.storyscape.network.StoriesResponse
import com.example.storyscape.network.StoryDto
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class StoriesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStoriesBinding
    private lateinit var adapter: StoryCardAdapter
    private var allStoriesList = listOf<StoryDto>()
    private var currentCategory = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupListeners()
        loadStoriesFromBackend()
    }

    private fun setupRecyclerView() {
        adapter = StoryCardAdapter(allStoriesList) { story ->
            navigateToStoryDetails(story.id)
        }
        binding.rvStoriesLibrary.layoutManager = LinearLayoutManager(this)
        binding.rvStoriesLibrary.adapter = adapter
    }

    private var featuredStoryId: String? = null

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
                            // Dynamically populate Featured Story Banner with the latest generated story
                            val latestStory = allStoriesList.firstOrNull()
                            if (latestStory != null) {
                                binding.cardFeaturedStory.visibility = View.VISIBLE
                                featuredStoryId = latestStory.id
                                binding.tvFeaturedTitle.text = latestStory.title
                                binding.tvFeaturedSubtitle.text = latestStory.description

                                val coverRes = if (!latestStory.coverImageRes.isNullOrEmpty()) {
                                    val resId = resources.getIdentifier(latestStory.coverImageRes, "drawable", packageName)
                                    if (resId != 0) resId else R.drawable.img_crystal_cave_hero
                                } else {
                                    R.drawable.img_crystal_cave_hero
                                }
                                binding.imgFeaturedCover.setImageResource(coverRes)
                            } else {
                                binding.cardFeaturedStory.visibility = View.GONE
                            }

                            filterStoriesByCategory(currentCategory)
                        }
                    } else {
                        Toast.makeText(this@StoriesActivity, "Failed to load stories from backend", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<StoriesResponse>, t: Throwable) {
                    Toast.makeText(this@StoriesActivity, "Connection error: offline mode", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }

    private fun setupListeners() {
        // Search Button click
        binding.btnSearch.setOnClickListener {
            Toast.makeText(this, "Search feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Featured Story banner click
        binding.cardFeaturedStory.setOnClickListener {
            featuredStoryId?.let { id ->
                navigateToStoryDetails(id)
            }
        }

        // Category Chips Click Listeners
        binding.chipAll.setOnClickListener {
            selectCategoryChip(binding.chipAll, binding.tvChipAll, "All")
        }
        binding.chipFantasy.setOnClickListener {
            selectCategoryChip(binding.chipFantasy, binding.tvChipFantasy, "Fantasy")
        }
        binding.chipAdventure.setOnClickListener {
            selectCategoryChip(binding.chipAdventure, binding.tvChipAdventure, "Adventure")
        }
        binding.chipAnimals.setOnClickListener {
            selectCategoryChip(binding.chipAnimals, binding.tvChipAnimals, "Animals")
        }
        binding.chipSpace.setOnClickListener {
            selectCategoryChip(binding.chipSpace, binding.tvChipSpace, "Space")
        }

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
            Toast.makeText(this, "Already on Stories Library", Toast.LENGTH_SHORT).show()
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

    private fun selectCategoryChip(selectedLayout: View, selectedTextView: TextView, categoryName: String) {
        currentCategory = categoryName
        val chips = listOf(
            binding.chipAll to binding.tvChipAll,
            binding.chipFantasy to binding.tvChipFantasy,
            binding.chipAdventure to binding.tvChipAdventure,
            binding.chipAnimals to binding.tvChipAnimals,
            binding.chipSpace to binding.tvChipSpace
        )

        for ((layout, textView) in chips) {
            if (layout == selectedLayout) {
                layout.setBackgroundResource(R.drawable.bg_chip_selected)
                textView.setTextColor(resources.getColor(R.color.white, theme))
                textView.setTypeface(null, android.graphics.Typeface.BOLD)
            } else {
                layout.setBackgroundResource(R.drawable.bg_chip_category)
                textView.setTextColor(resources.getColor(R.color.text_secondary, theme))
                textView.setTypeface(null, android.graphics.Typeface.NORMAL)
            }
        }

        filterStoriesByCategory(categoryName)
    }

    private fun filterStoriesByCategory(categoryName: String) {
        val filteredList = if (categoryName == "All") {
            allStoriesList
        } else {
            allStoriesList.filter { it.category.equals(categoryName, ignoreCase = true) }
        }

        adapter.updateList(filteredList)

        // Show/hide empty state based on results
        if (filteredList.isEmpty()) {
            binding.layoutEmptyState.visibility = View.VISIBLE
            binding.rvStoriesLibrary.visibility = View.GONE
        } else {
            binding.layoutEmptyState.visibility = View.GONE
            binding.rvStoriesLibrary.visibility = View.VISIBLE
        }
    }

    private fun navigateToStoryDetails(storyId: String) {
        val intent = Intent(this, StoryDetailsActivity::class.java).apply {
            putExtra("STORY_ID", storyId)
        }
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
}
