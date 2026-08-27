package com.example.storyscape.activities

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.animation.AlphaAnimation
import android.webkit.WebView
import android.webkit.WebViewClient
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

    // AR scene state — passed in from ARScanActivity or resolved from story category
    private var arSceneType: String = "crystal_cave"
    private var arKeywords: List<String> = emptyList()
    private var arWebViewReady = false

    companion object {
        private const val AR_SCAN_REQUEST_CODE = 2002
        // Intent extra keys used when launching from ARScanActivity
        const val EXTRA_AR_SCENE_TYPE = "AR_SCENE_TYPE"
        const val EXTRA_AR_KEYWORDS = "AR_KEYWORDS"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInteractiveStoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Dynamically load active story context
        storyId = intent.getStringExtra("STORY_ID") ?: "crystal_cave"

        // Accept AR scene hints passed from ARScanActivity (for dynamic AI-generated stories)
        arSceneType = intent.getStringExtra(EXTRA_AR_SCENE_TYPE) ?: resolveSceneTypeFromStoryId(storyId)
        arKeywords  = intent.getStringArrayListExtra(EXTRA_AR_KEYWORDS) ?: emptyList()

        // Initialize the AR WebView in the middle space
        setupArWebView()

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

    // ============================================================
    // AR SCENE RESOLVER — maps storyId / category → scene type
    // ============================================================

    private fun resolveSceneTypeFromStoryId(id: String): String = when (id) {
        "dino_valley"  -> "dino"
        "cosmic_reef"  -> "reef"
        "lost_phoenix" -> "phoenix"
        "galaxy_quest" -> "space"
        else           -> "crystal_cave"
    }

    private fun resolveSceneTypeFromCategory(category: String?): String = when (category) {
        "Adventure" -> "dino"
        "Space"     -> "space"
        "Animals"   -> "animal"
        else        -> "crystal_cave"   // Fantasy / unknown
    }

    // ============================================================
    // AR WEBVIEW SETUP
    // ============================================================

    private fun setupArWebView() {
        binding.arStoryWebview.apply {
            settings.javaScriptEnabled    = true
            settings.domStorageEnabled    = true
            settings.allowFileAccess      = true
            settings.allowContentAccess   = true
            setBackgroundColor(Color.TRANSPARENT)

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    arWebViewReady = true
                    // Trigger the AR compound now that the page is ready
                    triggerArScene(arSceneType, arKeywords)
                }
            }
            loadUrl("file:///android_asset/ar_view.html")
        }
    }

    /** Sends showModel() call to the WebView. Safe to call before or after page load. */
    private fun triggerArScene(sceneType: String, keywords: List<String>) {
        if (!arWebViewReady) return
        val kwJson = keywordsToJsonArray(keywords)
        binding.arStoryWebview.post {
            binding.arStoryWebview.loadUrl("javascript:window.showModel('$sceneType', $kwJson)")
        }
    }

    private fun keywordsToJsonArray(keywords: List<String>): String {
        val escaped = keywords.map { it.replace("\\", "\\\\").replace("\"", "\\\"") }
        return "[" + escaped.joinToString(",") { "\"$it\"" } + "]"
    }

    // ============================================================
    // DYNAMIC STORY FETCH
    // ============================================================

    private fun fetchDynamicStoryDetails() {
        // Show a loading placeholder while fetching
        sequences = listOf(
            StorySequence(
                sequenceNumber = 1,
                totalSequences = 1,
                characterName = "Lumina",
                dialogueText = "Gathering the magical elements of your story...",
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
                                    "Animals"   -> R.drawable.bg_story_cover_phoenix
                                    "Space"     -> R.drawable.bg_story_cover_galaxy
                                    else        -> R.drawable.img_crystal_cave_hero
                                }

                                val mappedSequences = serverDialogues.map { serverDiag ->
                                    StorySequence(
                                        sequenceNumber    = serverDiag.sequenceNumber,
                                        totalSequences    = serverDialogues.size,
                                        characterName     = serverDiag.characterName,
                                        dialogueText      = serverDiag.dialogueText,
                                        backgroundImageResId = bgResId,
                                        characterAvatarResId = R.drawable.img_lumina_avatar
                                    )
                                }

                                // Resolve AR scene from the real story category returned by NVIDIA
                                val resolvedScene = if (arSceneType == "crystal_cave" || arSceneType.isEmpty()) {
                                    resolveSceneTypeFromCategory(story.category)
                                } else {
                                    arSceneType
                                }

                                runOnUiThread {
                                    if (mappedSequences.isNotEmpty()) {
                                        sequences = mappedSequences
                                        currentSequenceIndex = 0
                                        displaySequence(0)
                                    }
                                    // Now trigger the correct AR scene
                                    arSceneType = resolvedScene
                                    triggerArScene(resolvedScene, arKeywords)
                                }
                                return
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    }

                    // Fallback — use preset sequences and keep the scene type we have
                    runOnUiThread {
                        Toast.makeText(this@InteractiveStoryActivity, "Loading local story content", Toast.LENGTH_SHORT).show()
                        initializeSequences()
                        displaySequence(0)
                        triggerArScene(arSceneType, arKeywords)
                    }
                }

                override fun onFailure(
                    call: retrofit2.Call<com.example.storyscape.network.StoryDetailsResponse>,
                    t: Throwable
                ) {
                    t.printStackTrace()
                    runOnUiThread {
                        Toast.makeText(this@InteractiveStoryActivity, "Offline mode – loading local content", Toast.LENGTH_SHORT).show()
                        initializeSequences()
                        displaySequence(0)
                        triggerArScene(arSceneType, arKeywords)
                    }
                }
            }
        )
    }

    // ============================================================
    // PRESET STORY SEQUENCES
    // ============================================================

    private fun initializeSequences() {
        sequences = when (storyId) {
            "dino_valley" -> listOf(
                StorySequence(1, 5, "Professor Darwin",
                    "Welcome to Dino Valley! Look at these massive primeval footprints. Something huge passed through here recently...",
                    R.drawable.bg_story_cover_dino, R.drawable.img_lumina_avatar),
                StorySequence(2, 5, "Professor Darwin",
                    "Did you hear that roar? A wild T-Rex is running toward our location! We must escape through the high canyon path!",
                    R.drawable.bg_story_cover_dino, R.drawable.img_lumina_avatar),
                StorySequence(3, 5, "Professor Darwin",
                    "The canyon is blocked by ancient volcanic vents. We need to align the volcanic ember core to open the emergency blast gate!",
                    R.drawable.bg_story_cover_dino, R.drawable.img_lumina_avatar),
                StorySequence(4, 5, "Professor Darwin",
                    "Look! There is the glowing volcanic amber core. We must scan the core with our AR scanner to align its frequencies!",
                    R.drawable.bg_story_cover_dino, R.drawable.img_lumina_avatar),
                StorySequence(5, 5, "Professor Darwin",
                    "Incredible! The volcanic vent blast gate is open, and we are safe in the research outpost. Let's test your knowledge!",
                    R.drawable.bg_story_cover_dino, R.drawable.img_lumina_avatar)
            )
            "cosmic_reef" -> listOf(
                StorySequence(1, 5, "Captain Finley",
                    "Welcome to the Cosmic Reef! Put on your deep-sea diving helmet. The alien bioluminescent aquatic coral is gorgeous down here!",
                    R.drawable.bg_story_cover_reef, R.drawable.img_lumina_avatar),
                StorySequence(2, 5, "Captain Finley",
                    "Look at the glowing alien jellyfish floating above the deep-sea rift. They react to our submersibles' mechanical lights!",
                    R.drawable.bg_story_cover_reef, R.drawable.img_lumina_avatar),
                StorySequence(3, 5, "Captain Finley",
                    "Oh no! A massive oceanic undercurrent has locked our submarine hatch. We must unlock the bioluminescent aqua shell-lock!",
                    R.drawable.bg_story_cover_reef, R.drawable.img_lumina_avatar),
                StorySequence(4, 5, "Captain Finley",
                    "There is the ancient bioluminescent aqua shell! Scan the shell in AR to release the underwater locking spell!",
                    R.drawable.bg_story_cover_reef, R.drawable.img_lumina_avatar),
                StorySequence(5, 5, "Captain Finley",
                    "Superb! The aqua shell has unlocked the hatch and our submarine has emerged safely. Ready to take the ocean quiz?",
                    R.drawable.bg_story_cover_reef, R.drawable.img_lumina_avatar)
            )
            "lost_phoenix" -> listOf(
                StorySequence(1, 5, "Ignis",
                    "Welcome to the Fiery Peak! I am Ignis. The legendary fire bird has lost its glowing crown crest, and the mountain is growing cold!",
                    R.drawable.bg_story_cover_phoenix, R.drawable.img_lumina_avatar),
                StorySequence(2, 5, "Ignis",
                    "The path to the volcanic nest is burning hot. Watch out for falling fire debris as we climb higher up the ridge!",
                    R.drawable.bg_story_cover_phoenix, R.drawable.img_lumina_avatar),
                StorySequence(3, 5, "Ignis",
                    "We found the nest! But the Phoenix Fire Emblem is deactivated. We need to gather the scattered flame runes to ignite it!",
                    R.drawable.bg_story_cover_phoenix, R.drawable.img_lumina_avatar),
                StorySequence(4, 5, "Ignis",
                    "Look! The ancient Fire Crest Emblem is right here. Scan the fiery emblem in AR to restore the Phoenix's fire!",
                    R.drawable.bg_story_cover_phoenix, R.drawable.img_lumina_avatar),
                StorySequence(5, 5, "Ignis",
                    "Magical! The Phoenix has reclaimed its fire crest and takes flight in brilliant glory! Let's lock in the magic with a quiz!",
                    R.drawable.bg_story_cover_phoenix, R.drawable.img_lumina_avatar)
            )
            "galaxy_quest" -> listOf(
                StorySequence(1, 5, "Commander Nova",
                    "Welcome to the bridge, cadet! We are navigating our starfighter through the dangerous Orion asteroid belt. Steady on the thrusters!",
                    R.drawable.bg_story_cover_galaxy, R.drawable.img_lumina_avatar),
                StorySequence(2, 5, "Commander Nova",
                    "Alert! An asteroid storm is approaching. We need to coordinate the ship's cockpit matrix to calculate a hyperspace escape vector!",
                    R.drawable.bg_story_cover_galaxy, R.drawable.img_lumina_avatar),
                StorySequence(3, 5, "Commander Nova",
                    "The nav-computer is offline! We must align the stellar cockpit navigation panel to restore primary thrusters!",
                    R.drawable.bg_story_cover_galaxy, R.drawable.img_lumina_avatar),
                StorySequence(4, 5, "Commander Nova",
                    "Here is the emergency cockpit matrix control panel! Scan the panel in AR to run the hyperspace calibration sequence!",
                    R.drawable.bg_story_cover_galaxy, R.drawable.img_lumina_avatar),
                StorySequence(5, 5, "Commander Nova",
                    "Outstanding! Hyperspace jump is complete, and we have entered safe orbit around sector 7. Ready for your space navigation exam?",
                    R.drawable.bg_story_cover_galaxy, R.drawable.img_lumina_avatar)
            )
            else -> listOf(
                StorySequence(1, 5, "Lumina",
                    "Welcome to the Crystal Cave! I am Lumina, your guide. Let's explore and find the hidden secrets of the crystals.",
                    R.drawable.img_crystal_cave_hero, R.drawable.img_lumina_avatar),
                StorySequence(2, 5, "Lumina",
                    "Look closely at the glowing roots! They seem to be forming a pattern we haven't seen before. Can you trace it?",
                    R.drawable.img_crystal_cave_hero, R.drawable.img_lumina_avatar),
                StorySequence(3, 5, "Lumina",
                    "Look! A sleeping crystal dragon blockades our path ahead. We must tread carefully to not wake it up.",
                    R.drawable.img_crystal_cave_hero, R.drawable.img_lumina_avatar),
                StorySequence(4, 5, "Lumina",
                    "We found the cave's heart! The magic crystal of Lumara is floating right here. Touch it to activate the spell!",
                    R.drawable.img_crystal_cave_hero, R.drawable.img_lumina_avatar),
                StorySequence(5, 5, "Lumina",
                    "The crystal's magical energy is surging! The path is saved, but we must test your knowledge to lock in the spell. Ready?",
                    R.drawable.img_crystal_cave_hero, R.drawable.img_lumina_avatar)
            )
        }
    }

    // ============================================================
    // DISPLAY SEQUENCE
    // ============================================================

    private fun displaySequence(index: Int) {
        val seq = sequences[index]

        val fadeIn = AlphaAnimation(0.0f, 1.0f).apply {
            duration = 400
            fillAfter = true
        }

        binding.tvCharacterName.text = seq.characterName
        binding.tvDialogueText.text  = seq.dialogueText
        binding.tvDialogueText.startAnimation(fadeIn)

        binding.tvProgressCounter.text = "${seq.sequenceNumber}/${seq.totalSequences}"
        val progressPercentage = (seq.sequenceNumber.toFloat() / seq.totalSequences.toFloat() * 100).toInt()
        binding.progressStory.progress = progressPercentage

        binding.ivStoryBg.setImageResource(seq.backgroundImageResId)
        binding.ivCharacterAvatar.setImageResource(seq.characterAvatarResId)

        if (index == sequences.size - 2 && sequences.size >= 2) {
            val scanText = when (storyId) {
                "dino_valley"  -> "Scan Volcano Core"
                "cosmic_reef"  -> "Scan Bioluminescent Shell"
                "lost_phoenix" -> "Scan Phoenix Crest"
                "galaxy_quest" -> "Scan Navigation Panel"
                else           -> "Scan in AR"
            }
            binding.btnStoryContinue.text = scanText
            binding.btnStoryContinue.setIconResource(R.drawable.ic_scan_nav)
        } else {
            binding.btnStoryContinue.text = "Continue"
            binding.btnStoryContinue.setIconResource(R.drawable.ic_arrow_right)
        }
    }

    // ============================================================
    // LISTENERS
    // ============================================================

    private fun setupListeners() {
        binding.btnStoryClose.setOnClickListener {
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        binding.btnStorySound.setOnClickListener {
            Toast.makeText(this, "Audio narration started...", Toast.LENGTH_SHORT).show()
        }

        binding.btnStoryContinue.setOnClickListener {
            if (currentSequenceIndex == sequences.size - 2 && sequences.size >= 2) {
                // Launch ARScanActivity for the in-story scan step
                val intent = Intent(this, ARScanActivity::class.java).apply {
                    putExtra("STORY_ID", storyId)
                }
                startActivityForResult(intent, AR_SCAN_REQUEST_CODE)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            } else if (currentSequenceIndex < sequences.size - 1) {
                currentSequenceIndex++
                displaySequence(currentSequenceIndex)
            } else {
                val intent = Intent(this, QuizActivity::class.java).apply {
                    putExtra("STORY_ID", storyId)
                }
                startActivity(intent)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                finish()
            }
        }
    }

    // ============================================================
    // AR SCAN RESULT
    // ============================================================

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AR_SCAN_REQUEST_CODE && resultCode == RESULT_OK) {
            val scanCompleted = data?.getBooleanExtra("SCAN_COMPLETED", false) ?: false
            if (scanCompleted && sequences.size >= 2) {
                currentSequenceIndex = sequences.size - 1
                displaySequence(currentSequenceIndex)
                val successMessage = when (storyId) {
                    "dino_valley"  -> "🌋 Volcanic Emergency Outpost blast gate opened!"
                    "cosmic_reef"  -> "🌊 Deep sea submarine hatch lock disengaged!"
                    "lost_phoenix" -> "🔥 Legendary Phoenix Fire Crest restored!"
                    "galaxy_quest" -> "🚀 Starfighter Hyperspace drive calibrated!"
                    else           -> "✨ Magic Crystal Core aligned successfully!"
                }
                Toast.makeText(this, successMessage, Toast.LENGTH_LONG).show()
            }
        }
    }
}
