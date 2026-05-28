package com.example.storyscape.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.storyscape.databinding.ItemStoryCardBinding
import com.example.storyscape.network.StoryDto
import com.example.storyscape.R

class StoryCardAdapter(
    private var stories: List<StoryDto>,
    private val onStoryClick: (StoryDto) -> Unit
) : RecyclerView.Adapter<StoryCardAdapter.StoryViewHolder>() {

    inner class StoryViewHolder(private val binding: ItemStoryCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(story: StoryDto) {
            binding.tvStoryTitle.text = story.title
            binding.tvStoryDescription.text = story.description
            
            val context = itemView.context
            val imgResId = if (!story.coverImageRes.isNullOrEmpty()) {
                val res = context.resources.getIdentifier(story.coverImageRes, "drawable", context.packageName)
                if (res != 0) res else R.drawable.img_crystal_cave_hero
            } else {
                R.drawable.img_crystal_cave_hero
            }
            binding.imgStoryCover.setImageResource(imgResId)
            
            binding.tvStoryDuration.text = story.duration
            binding.tvStoryXp.text = "+${story.xpReward} XP"
            binding.tvStoryDifficulty.text = story.difficulty

            // Handle card clicks
            binding.root.setOnClickListener {
                onStoryClick(story)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StoryViewHolder {
        val binding = ItemStoryCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return StoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StoryViewHolder, position: Int) {
        holder.bind(stories[position])
    }

    override fun getItemCount(): Int = stories.size

    // Clean API to filter/update list dynamically
    fun updateList(newStories: List<StoryDto>) {
        stories = newStories
        notifyDataSetChanged()
    }
}
