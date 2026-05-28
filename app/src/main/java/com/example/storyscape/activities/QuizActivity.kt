package com.example.storyscape.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AlphaAnimation
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.storyscape.R
import com.example.storyscape.databinding.ActivityQuizBinding
import com.example.storyscape.models.QuizQuestion

data class ServerQuizQuestion(
    val questionText: String,
    val options: List<String>,
    val correctAnswerIndex: Int
)

class QuizActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQuizBinding
    private var currentQuestionIndex = 0
    private var score = 0
    private var selectedOptionIndex = -1
    private lateinit var questions: List<QuizQuestion>
    private var storyId = "crystal_cave"

    // Store references to the option UI elements for easy state management
    private lateinit var optionContainers: List<RelativeLayout>
    private lateinit var optionTexts: List<TextView>
    private lateinit var checkIcons: List<View>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQuizBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Group the options to iterate easily using ViewBinding camelCase conversion
        optionContainers = listOf(
            binding.llOption1,
            binding.llOption2,
            binding.llOption3,
            binding.llOption4
        )

        optionTexts = listOf(
            binding.tvOption1Text,
            binding.tvOption2Text,
            binding.tvOption3Text,
            binding.tvOption4Text
        )

        checkIcons = listOf(
            binding.ivOption1Check,
            binding.ivOption2Check,
            binding.ivOption3Check,
            binding.ivOption4Check
        )

        storyId = intent.getStringExtra("STORY_ID") ?: "crystal_cave"

        val presets = listOf("crystal_cave", "dino_valley", "cosmic_reef", "lost_phoenix", "galaxy_quest")
        if (storyId in presets) {
            initializeQuestions(storyId)
            displayQuestion(currentQuestionIndex)
            setupListeners()
        } else {
            setupPlaceholderQuestions()
            displayQuestion(currentQuestionIndex)
            setupListeners()
            fetchDynamicQuiz()
        }
    }

    private fun setupPlaceholderQuestions() {
        questions = List(5) { index ->
            QuizQuestion(
                questionNumber = index + 1,
                totalQuestions = 5,
                title = "LOADING QUIZ",
                questionText = "Magic wizard energy is formulating question ${index + 1}...",
                characterImageResId = R.drawable.img_lumina_avatar,
                options = listOf("...", "...", "...", "..."),
                correctAnswerIndex = 0
            )
        }
    }

    private fun fetchDynamicQuiz() {
        com.example.storyscape.network.ApiClient.apiService.getStoryDetails(storyId).enqueue(
            object : retrofit2.Callback<com.example.storyscape.network.StoryDetailsResponse> {
                override fun onResponse(
                    call: retrofit2.Call<com.example.storyscape.network.StoryDetailsResponse>,
                    response: retrofit2.Response<com.example.storyscape.network.StoryDetailsResponse>
                ) {
                    val body = response.body()
                    if (response.isSuccessful && body != null && body.success) {
                        val story = body.story
                        val quizJson = story.quiz
                        if (!quizJson.isNullOrEmpty()) {
                            try {
                                val serverQuestions = com.google.gson.Gson().fromJson(
                                    quizJson,
                                    Array<ServerQuizQuestion>::class.java
                                ).toList()

                                if (serverQuestions.isNotEmpty()) {
                                    val mappedQuestions = serverQuestions.mapIndexed { idx, sq ->
                                        QuizQuestion(
                                            questionNumber = idx + 1,
                                            totalQuestions = serverQuestions.size,
                                            title = "STORY CHECK",
                                            questionText = sq.questionText,
                                            characterImageResId = R.drawable.img_lumina_avatar,
                                            options = sq.options,
                                            correctAnswerIndex = sq.correctAnswerIndex
                                        )
                                    }

                                    runOnUiThread {
                                        questions = mappedQuestions
                                        displayQuestion(currentQuestionIndex)
                                    }
                                    return
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    }
                    runOnUiThread {
                        Toast.makeText(this@QuizActivity, "Failed to load custom quiz, using preset fallback", Toast.LENGTH_SHORT).show()
                        initializeQuestions("crystal_cave")
                        displayQuestion(currentQuestionIndex)
                    }
                }

                override fun onFailure(
                    call: retrofit2.Call<com.example.storyscape.network.StoryDetailsResponse>,
                    t: Throwable
                ) {
                    t.printStackTrace()
                    runOnUiThread {
                        Toast.makeText(this@QuizActivity, "Offline mode – loading local preset backup", Toast.LENGTH_SHORT).show()
                        initializeQuestions("crystal_cave")
                        displayQuestion(currentQuestionIndex)
                    }
                }
            }
        )
    }

    private fun initializeQuestions(storyKey: String) {
        questions = when (storyKey) {
            "dino_valley" -> listOf(
                QuizQuestion(
                    questionNumber = 1,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What primeval evidence did Professor Darwin discover first?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Primeval Footprints", "Dinosaur Bones", "Fossilized Eggs", "Research Outpost"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 2,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What wild beast was running toward the explorer's location?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Wild T-Rex", "Velociraptor", "Stegosaurus", "Triceratops"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 3,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What did we need to align to open the blast gate?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Volcanic Amber Core", "Star Cockpit Matrix", "Submarine Hatch", "Crystal Cave Spell"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 4,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What tool did you use to scan the amber core?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("AR Scanner", "Laser Saber", "Deep Sea Compass", "Navigation Panel"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 5,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "Where did the explorer safely end up at the end?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Research Outpost", "Volcano Pit", "Underwater Lab", "Sky Sanctuary"),
                    correctAnswerIndex = 0
                )
            )
            "cosmic_reef" -> listOf(
                QuizQuestion(
                    questionNumber = 1,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What gear did Captain Finley ask you to put on?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Diving Helmet", "Space Helmet", "Glider Wings", "Fireproof Boots"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 2,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What alien creature was floating above the deep-sea rift?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Bioluminescent Jellyfish", "Neon Whale", "Legendary Phoenix", "Crystal Dragon"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 3,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What locked our submarine hatch under the current?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Oceanic Undercurrent", "Thick Seaweed", "Giant Iceberg", "Sudden Sandstorm"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 4,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What ancient object did Captain Finley ask you to scan in AR?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Bioluminescent Aqua Shell", "Cockpit Panel", "Volcano Outpost", "Crystal Gemstone"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 5,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "Where did the submarine dock safely after clearing seaweed?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Sky Sanctuary", "Research Outpost", "Undersea Lab", "Star Orbit"),
                    correctAnswerIndex = 2
                )
            )
            "lost_phoenix" -> listOf(
                QuizQuestion(
                    questionNumber = 1,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What legendary creature has lost its glowing crown crest?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Fire Bird", "Neon Whale", "Primeval T-Rex", "Sky Dragon"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 2,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What was the ridge climbing condition like?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Burning Hot", "Freezing Cold", "Extremely Windy", "Zero Gravity"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 3,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What emblem did we find deactivated in the nest?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Phoenix Fire Emblem", "Volcanic Vent Core", "Submarine Hatch", "Cockpit Matrix"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 4,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What did we scan in AR to restore the Phoenix's fire?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Fiery Emblem", "Cave Crystal", "Aqua Shell", "Navigation Cockpit"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 5,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What did the Phoenix do after its fire was restored?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Took flight in glory", "Slept in the cave", "Swam in the ocean", "Ran into the woods"),
                    correctAnswerIndex = 0
                )
            )
            "galaxy_quest" -> listOf(
                QuizQuestion(
                    questionNumber = 1,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What dangerous belt was Commander Nova navigating through?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Orion Asteroid Belt", "Volcanic Vent System", "Bioluminescent Coral", "Floating Cloud Islands"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 2,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What warning event was detected approaching the cockpit?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Asteroid Storm", "Volcano Eruption", "Undercurrent", "T-Rex Roar"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 3,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What control panel did we need to align in the cockpit?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Emergency Cockpit Matrix", "Volcanic Vent Core", "Submarine Hatch", "Crystal Spell Key"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 4,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "Pointing your camera at the cockpit navigation panel restored what?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Primary Thrusters & METS Link", "Wind Gemstone", "Bioluminescent Power", "Volcanic Gate"),
                    correctAnswerIndex = 0
                ),
                QuizQuestion(
                    questionNumber = 5,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "Where did the starfighter enter safe orbit at the end?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Sector 7", "Deep Sea Lab", "Research Outpost", "Sky Sanctuary"),
                    correctAnswerIndex = 0
                )
            )
            else -> listOf(
                QuizQuestion(
                    questionNumber = 1,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What was the dragon's name?",
                    characterImageResId = R.drawable.img_crystal_cave_hero,
                    options = listOf("Ember", "Ignis", "Spark", "Cinder"),
                    correctAnswerIndex = 2 // Spark
                ),
                QuizQuestion(
                    questionNumber = 2,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What was the magical guide's name?",
                    characterImageResId = R.drawable.img_lumina_avatar,
                    options = listOf("Lumina", "Nova", "Stella", "Aurora"),
                    correctAnswerIndex = 0 // Lumina
                ),
                QuizQuestion(
                    questionNumber = 3,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What did Lumina ask you to trace in the cave?",
                    characterImageResId = R.drawable.img_crystal_cave_hero,
                    options = listOf("Crystal Heart", "Glowing Roots", "Dragon's Tail", "Cave Wall"),
                    correctAnswerIndex = 1 // Glowing Roots
                ),
                QuizQuestion(
                    questionNumber = 4,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What was the magic crystal's name?",
                    characterImageResId = R.drawable.img_crystal_cave_hero,
                    options = listOf("Lumara", "Solaria", "Aethel", "Obsidian"),
                    correctAnswerIndex = 0 // Lumara
                ),
                QuizQuestion(
                    questionNumber = 5,
                    totalQuestions = 5,
                    title = "STORY CHECK",
                    questionText = "What state was the dragon in when we met it?",
                    characterImageResId = R.drawable.img_crystal_cave_hero,
                    options = listOf("Flying", "Eating", "Sleeping", "Roaring"),
                    correctAnswerIndex = 2 // Sleeping
                )
            )
        }
    }

    private fun displayQuestion(index: Int) {
        val q = questions[index]

        // Transition fade animation for question
        val fadeIn = AlphaAnimation(0.0f, 1.0f).apply {
            duration = 450
            fillAfter = true
        }

        binding.tvQuestionText.text = q.questionText
        binding.tvQuestionText.startAnimation(fadeIn)

        binding.ivQuestionIllustration.setImageResource(q.characterImageResId)

        // Set option texts
        for (i in 0 until 4) {
            optionTexts[i].text = q.options[i]
        }

        // Update progress counter text & progress bar
        binding.tvQuizProgress.text = "${q.questionNumber}/${q.totalQuestions}"
        val progressPercentage = (q.questionNumber.toFloat() / q.totalQuestions.toFloat() * 100).toInt()
        binding.progressQuiz.progress = progressPercentage

        // Reset selected option
        resetOptionsUI()
    }

    private fun resetOptionsUI() {
        selectedOptionIndex = -1
        for (i in 0 until 4) {
            optionContainers[i].setBackgroundResource(R.drawable.bg_quiz_option)
            checkIcons[i].visibility = View.INVISIBLE
        }
    }

    private fun selectOption(index: Int) {
        // Reset previously selected UI
        resetOptionsUI()

        // Highlight selected option
        selectedOptionIndex = index
        optionContainers[index].setBackgroundResource(R.drawable.bg_quiz_option_selected)
        checkIcons[index].visibility = View.VISIBLE
    }

    private fun setupListeners() {
        // Close Button
        binding.btnQuizClose.setOnClickListener {
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        // Option selection listeners
        for (i in 0 until 4) {
            optionContainers[i].setOnClickListener {
                selectOption(i)
            }
        }

        // Next Button
        binding.btnQuizNext.setOnClickListener {
            if (selectedOptionIndex == -1) {
                Toast.makeText(this, "Please select an answer to continue.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Check correctness
            if (selectedOptionIndex == questions[currentQuestionIndex].correctAnswerIndex) {
                score++
            }

            // Go to next question or Results
            if (currentQuestionIndex < questions.size - 1) {
                currentQuestionIndex++
                displayQuestion(currentQuestionIndex)
            } else {
                val intent = Intent(this, ResultsActivity::class.java).apply {
                    putExtra("SCORE", score)
                    putExtra("TOTAL_QUESTIONS", questions.size)
                }
                startActivity(intent)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                finish()
            }
        }
    }
}
