package com.example.storyscape.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.storyscape.R
import com.example.storyscape.databinding.ItemHomeStoryCardBinding
import com.example.storyscape.network.StoryDto

class HomeStoryAdapter(
    private var stories: List<StoryDto>,
    private val onStoryClick: (StoryDto) -> Unit
) : RecyclerView.Adapter<HomeStoryAdapter.HomeStoryViewHolder>() {

    inner class HomeStoryViewHolder(private val binding: ItemHomeStoryCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(story: StoryDto) {
            binding.tvStoryTitle.text = story.title
            binding.tvStoryMeta.text = "${story.duration} · ${story.difficulty}"

            val context = itemView.context
            val imgResId = if (!story.coverImageRes.isNullOrEmpty()) {
                val res = context.resources.getIdentifier(story.coverImageRes, "drawable", context.packageName)
                if (res != 0) res else R.drawable.img_crystal_cave_hero
            } else {
                R.drawable.img_crystal_cave_hero
            }
            binding.imgStoryCover.setImageResource(imgResId)

            binding.root.setOnClickListener {
                onStoryClick(story)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HomeStoryViewHolder {
        val binding = ItemHomeStoryCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HomeStoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HomeStoryViewHolder, position: Int) {
        holder.bind(stories[position])
    }

    override fun getItemCount(): Int = stories.size

    fun updateList(newStories: List<StoryDto>) {
        stories = newStories
        notifyDataSetChanged()
    }
}
