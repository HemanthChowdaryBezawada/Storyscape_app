package com.example.storyscape.activities

import android.content.Intent
import android.os.Bundle
import android.view.animation.AlphaAnimation
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.storyscape.R
import com.example.storyscape.databinding.ActivityInteractiveStoryBinding
import com.example.storyscape.models.StorySequence

data class ServerDialogue(
    val sequenceNumber: Int,
    val characterName: String,
    val dialogueText: String
)

class InteractiveStoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInteractiveStoryBinding
    private var currentSequenceIndex = 0
    private lateinit var sequences: List<StorySequence>
    private var storyId = "crystal_cave"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInteractiveStoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Dynamically load active story context
        storyId = intent.getStringExtra("STORY_ID") ?: "crystal_cave"

        val presets = listOf("crystal_cave", "dino_valley", "cosmic_reef", "lost_phoenix", "galaxy_quest")
        if (storyId in presets) {
            initializeSequences()
            displaySequence(currentSequenceIndex)
            setupListeners()
        } else {
            setupListeners()
            fetchDynamicStoryDetails()
        }
    }

    private fun fetchDynamicStoryDetails() {
        // Temporarily set a dummy loading sequence so no crash occurs while loading
        sequences = listOf(
            StorySequence(
                sequenceNumber = 1,
                totalSequences = 1,
                characterName = "Lumina",
                dialogueText = "Lumina is gathering the magical dynamic elements of this story scape...",
                backgroundImageResId = R.drawable.img_crystal_cave_hero,
                characterAvatarResId = R.drawable.img_lumina_avatar
            )
        )
        displaySequence(0)

        com.example.storyscape.network.ApiClient.apiService.getStoryDetails(storyId).enqueue(
            object : retrofit2.Callback<com.example.storyscape.network.StoryDetailsResponse> {
                override fun onResponse(
                    call: retrofit2.Call<com.example.storyscape.network.StoryDetailsResponse>,
                    response: retrofit2.Response<com.example.storyscape.network.StoryDetailsResponse>
                ) {
                    val body = response.body()
                    if (response.isSuccessful && body != null && body.success) {
                        val story = body.story
                        val dialoguesJson = story.dialogues
                        if (!dialoguesJson.isNullOrEmpty()) {
                            try {
                                val serverDialogues = com.google.gson.Gson().fromJson(
                                    dialoguesJson,
                                    Array<ServerDialogue>::class.java
                                ).toList()

                                val bgResId = when (story.category) {
                                    "Adventure" -> R.drawable.bg_story_cover_reef
                                    "Animals" -> R.drawable.bg_story_cover_phoenix
                                    "Space" -> R.drawable.bg_story_cover_galaxy
                                    else -> R.drawable.img_crystal_cave_hero
                                }

                                val mappedSequences = serverDialogues.map { serverDiag ->
                                    StorySequence(
                                        sequenceNumber = serverDiag.sequenceNumber,
                                        totalSequences = serverDialogues.size,
                                        characterName = serverDiag.characterName,
                                        dialogueText = serverDiag.dialogueText,
                                        backgroundImageResId = bgResId,
                                        characterAvatarResId = R.drawable.img_lumina_avatar
                                    )
                                }

                                runOnUiThread {
                                    if (mappedSequences.isNotEmpty()) {
                                        sequences = mappedSequences
                                        currentSequenceIndex = 0
                                        displaySequence(0)
                                    }
                                }
                                return
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    }
                    
                    runOnUiThread {
                        Toast.makeText(this@InteractiveStoryActivity, "Failed to load custom dialogues, using preset fallback", Toast.LENGTH_SHORT).show()
                        initializeSequences()
                        displaySequence(0)
                    }
                }

                override fun onFailure(call: retrofit2.Call<com.example.storyscape.network.StoryDetailsResponse>, t: Throwable) {
                    t.printStackTrace()
                    runOnUiThread {
                        Toast.makeText(this@InteractiveStoryActivity, "Offline mode – loading local preset backup", Toast.LENGTH_SHORT).show()
                        initializeSequences()
                        displaySequence(0)
                    }
                }
            }
        )
    }

    private fun initializeSequences() {
        sequences = when (storyId) {
            "dino_valley" -> listOf(
                StorySequence(
                    sequenceNumber = 1,
                    totalSequences = 5,
                    characterName = "Professor Darwin",
                    dialogueText = "Welcome to Dino Valley! Look at these massive primeval footprints. Something huge passed through here recently...",
                    backgroundImageResId = R.drawable.bg_story_cover_dino,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 2,
                    totalSequences = 5,
                    characterName = "Professor Darwin",
                    dialogueText = "Did you hear that roar? A wild T-Rex is running toward our location! We must escape through the high canyon path!",
                    backgroundImageResId = R.drawable.bg_story_cover_dino,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 3,
                    totalSequences = 5,
                    characterName = "Professor Darwin",
                    dialogueText = "The canyon is blocked by ancient volcanic vents. We need to align the volcanic ember core to open the emergency blast gate!",
                    backgroundImageResId = R.drawable.bg_story_cover_dino,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 4,
                    totalSequences = 5,
                    characterName = "Professor Darwin",
                    dialogueText = "Look! There is the glowing volcanic amber core. We must scan the core with our AR scanner to align its frequencies!",
                    backgroundImageResId = R.drawable.bg_story_cover_dino,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 5,
                    totalSequences = 5,
                    characterName = "Professor Darwin",
                    dialogueText = "Incredible! The volcanic vent blast gate is open, and we are safe in the research outpost. Let's test your knowledge to secure the area!",
                    backgroundImageResId = R.drawable.bg_story_cover_dino,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                )
            )
            "cosmic_reef" -> listOf(
                StorySequence(
                    sequenceNumber = 1,
                    totalSequences = 5,
                    characterName = "Captain Finley",
                    dialogueText = "Welcome to the Cosmic Reef! Put on your deep-sea diving helmet. The alien bioluminescent aquatic coral is gorgeous down here!",
                    backgroundImageResId = R.drawable.bg_story_cover_reef,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 2,
                    totalSequences = 5,
                    characterName = "Captain Finley",
                    dialogueText = "Look at the glowing alien jellyfish floating above the deep-sea rift. They seem to react to our submersibles' mechanical lights!",
                    backgroundImageResId = R.drawable.bg_story_cover_reef,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 3,
                    totalSequences = 5,
                    characterName = "Captain Finley",
                    dialogueText = "Oh no! A massive oceanic undercurrent has locked our submarine hatch. We must unlock the bioluminescent aqua shell shell-lock!",
                    backgroundImageResId = R.drawable.bg_story_cover_reef,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 4,
                    totalSequences = 5,
                    characterName = "Captain Finley",
                    dialogueText = "There is the ancient bioluminescent aqua shell! Scan the shell in AR to release the underwater locking spell!",
                    backgroundImageResId = R.drawable.bg_story_cover_reef,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 5,
                    totalSequences = 5,
                    characterName = "Captain Finley",
                    dialogueText = "Superb! The aqua shell has unlocked the hatch and our submarine has emerged safely. Ready to take the ocean quiz?",
                    backgroundImageResId = R.drawable.bg_story_cover_reef,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                )
            )
            "lost_phoenix" -> listOf(
                StorySequence(
                    sequenceNumber = 1,
                    totalSequences = 5,
                    characterName = "Ignis",
                    dialogueText = "Welcome to the Fiery Peak! I am Ignis. The legendary fire bird has lost its glowing crown crest, and the mountain is growing cold!",
                    backgroundImageResId = R.drawable.bg_story_cover_phoenix,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 2,
                    totalSequences = 5,
                    characterName = "Ignis",
                    dialogueText = "The path to the volcanic nest is burning hot. Watch out for falling fire debris as we climb higher up the ridge!",
                    backgroundImageResId = R.drawable.bg_story_cover_phoenix,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 3,
                    totalSequences = 5,
                    characterName = "Ignis",
                    dialogueText = "We found the nest! But the Phoenix Fire Emblem is deactivated. We need to gather the scattered flame runes to ignite it!",
                    backgroundImageResId = R.drawable.bg_story_cover_phoenix,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 4,
                    totalSequences = 5,
                    characterName = "Ignis",
                    dialogueText = "Look! The ancient Fire Crest Emblem is right here. Scan the fiery emblem in AR to restore the Phoenix's fire!",
                    backgroundImageResId = R.drawable.bg_story_cover_phoenix,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 5,
                    totalSequences = 5,
                    characterName = "Ignis",
                    dialogueText = "Magical! The Phoenix has reclaimed its fire crest and takes flight in brilliant glory! Let's lock in the magic with a quiz!",
                    backgroundImageResId = R.drawable.bg_story_cover_phoenix,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                )
            )
            "galaxy_quest" -> listOf(
                StorySequence(
                    sequenceNumber = 1,
                    totalSequences = 5,
                    characterName = "Commander Nova",
                    dialogueText = "Welcome to the bridge, cadet! We are navigating our starfighter through the dangerous Orion asteroid belt. Steady on the thrusters!",
                    backgroundImageResId = R.drawable.bg_story_cover_galaxy,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 2,
                    totalSequences = 5,
                    characterName = "Commander Nova",
                    dialogueText = "Alert! An asteroid storm is approaching. We need to coordinate the ship's cockpit matrix to calculate a hyperspace escape vector!",
                    backgroundImageResId = R.drawable.bg_story_cover_galaxy,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 3,
                    totalSequences = 5,
                    characterName = "Commander Nova",
                    dialogueText = "The nav-computer is offline! We must align the stellar cockpit navigation panel to restore primary thrusters!",
                    backgroundImageResId = R.drawable.bg_story_cover_galaxy,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 4,
                    totalSequences = 5,
                    characterName = "Commander Nova",
                    dialogueText = "Here is the emergency cockpit matrix control panel! Scan the panel in AR to run the hyperspace calibration sequence!",
                    backgroundImageResId = R.drawable.bg_story_cover_galaxy,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 5,
                    totalSequences = 5,
                    characterName = "Commander Nova",
                    dialogueText = "Outstanding! Hyperspace jump is complete, and we have entered safe orbit around sector 7. Ready for your space navigation exam?",
                    backgroundImageResId = R.drawable.bg_story_cover_galaxy,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                )
            )
            else -> listOf(
                StorySequence(
                    sequenceNumber = 1,
                    totalSequences = 5,
                    characterName = "Lumina",
                    dialogueText = "Welcome to the Crystal Cave! I am Lumina, your guide. Let's explore and find the hidden secrets of the crystals.",
                    backgroundImageResId = R.drawable.img_crystal_cave_hero,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 2,
                    totalSequences = 5,
                    characterName = "Lumina",
                    dialogueText = "Look closely at the glowing roots! They seem to be forming a pattern we haven't seen before. Can you trace it?",
                    backgroundImageResId = R.drawable.img_crystal_cave_hero,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 3,
                    totalSequences = 5,
                    characterName = "Lumina",
                    dialogueText = "Look! A sleeping crystal dragon blockades our path ahead. We must tread carefully to not wake it up.",
                    backgroundImageResId = R.drawable.img_crystal_cave_hero,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 4,
                    totalSequences = 5,
                    characterName = "Lumina",
                    dialogueText = "We found the cave's heart! The magic crystal of Lumara is floating right here. Touch it to activate the spell!",
                    backgroundImageResId = R.drawable.img_crystal_cave_hero,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                ),
                StorySequence(
                    sequenceNumber = 5,
                    totalSequences = 5,
                    characterName = "Lumina",
                    dialogueText = "The crystal's magical energy is surging! The path is saved, but we must test your knowledge to lock in the spell. Ready?",
                    backgroundImageResId = R.drawable.img_crystal_cave_hero,
                    characterAvatarResId = R.drawable.img_lumina_avatar
                )
            )
        }
    }

    private fun displaySequence(index: Int) {
        val seq = sequences[index]

        // Smooth text change animation (fade in)
        val fadeIn = AlphaAnimation(0.0f, 1.0f).apply {
            duration = 400
            fillAfter = true
        }

        binding.tvCharacterName.text = seq.characterName
        binding.tvDialogueText.text = seq.dialogueText
        binding.tvDialogueText.startAnimation(fadeIn)

        // Update progress counter text & progress bar
        binding.tvProgressCounter.text = "${seq.sequenceNumber}/${seq.totalSequences}"
        val progressPercentage = (seq.sequenceNumber.toFloat() / seq.totalSequences.toFloat() * 100).toInt()
        binding.progressStory.progress = progressPercentage

        // Set backgrounds and avatar if customizable
        binding.ivStoryBg.setImageResource(seq.backgroundImageResId)
        binding.ivCharacterAvatar.setImageResource(seq.characterAvatarResId)

        // Dynamically change Continue Button text & icon on the AR Scan step (second-to-last sequence)
        if (index == sequences.size - 2 && sequences.size >= 2) {
            val scanText = when (storyId) {
                "dino_valley" -> "Scan Volcano Core"
                "cosmic_reef" -> "Scan Bioluminescent Shell"
                "lost_phoenix" -> "Scan Phoenix Crest"
                "galaxy_quest" -> "Scan Navigation Panel"
                else -> "Scan Cave in AR"
            }
            binding.btnStoryContinue.text = scanText
            binding.btnStoryContinue.setIconResource(R.drawable.ic_scan_nav)
        } else {
            binding.btnStoryContinue.text = "Continue"
            binding.btnStoryContinue.setIconResource(R.drawable.ic_arrow_right)
        }
    }

    private fun setupListeners() {
        // Exit Story
        binding.btnStoryClose.setOnClickListener {
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        // Toggle Audio Toast
        binding.btnStorySound.setOnClickListener {
            Toast.makeText(this, "Audio narration started...", Toast.LENGTH_SHORT).show()
        }

        // Continue Button
        binding.btnStoryContinue.setOnClickListener {
            if (currentSequenceIndex == sequences.size - 2 && sequences.size >= 2) {
                // Launch ARScanActivity to scan the magical core!
                val intent = Intent(this, ARScanActivity::class.java).apply {
                    putExtra("STORY_ID", storyId)
                }
                startActivityForResult(intent, AR_SCAN_REQUEST_CODE)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            } else if (currentSequenceIndex < sequences.size - 1) {
                currentSequenceIndex++
                displaySequence(currentSequenceIndex)
            } else {
                // Navigate to Quiz Screen
                val intent = Intent(this, QuizActivity::class.java).apply {
                    putExtra("STORY_ID", storyId)
                }
                startActivity(intent)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                finish()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AR_SCAN_REQUEST_CODE && resultCode == RESULT_OK) {
            val scanCompleted = data?.getBooleanExtra("SCAN_COMPLETED", false) ?: false
            if (scanCompleted && sequences.size >= 2) {
                // Automatically advance to the last sequence upon successful AR scanning
                currentSequenceIndex = sequences.size - 1
                displaySequence(currentSequenceIndex)
                val successMessage = when (storyId) {
                    "dino_valley" -> "🌋 Volcanic Emergency Outpost blast gate opened!"
                    "cosmic_reef" -> "🌊 Deep sea submarine hatch lock disengaged!"
                    "lost_phoenix" -> "🔥 Legendary Phoenix Fire Crest restored!"
                    "galaxy_quest" -> "🚀 Starfighter Hyperspace drive calibrated!"
                    else -> "✨ Magic Crystal Core aligned successfully!"
                }
                Toast.makeText(this, successMessage, Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        private const val AR_SCAN_REQUEST_CODE = 2002
    }
}


