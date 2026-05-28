package com.example.storyscape.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.storyscape.databinding.ActivitySettingsBinding
import com.example.storyscape.utils.ImageHelper
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupWindowInsets()
        renderUserProfile()
        setupListeners()
    }

    private fun setupWindowInsets() {
        // Adjust top padding of settings_header based on top status bar inset
        ViewCompat.setOnApplyWindowInsetsListener(binding.settingsHeader) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                view.paddingLeft,
                systemBars.top + (16 * resources.displayMetrics.density).toInt(),
                view.paddingRight,
                view.paddingBottom
            )
            insets
        }

        // Adjust bottom padding of settings_scroll based on navigation bar inset
        binding.settingsScroll.clipToPadding = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.settingsScroll) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                systemBars.bottom + (36 * resources.displayMetrics.density).toInt()
            )
            insets
        }
    }

    override fun onResume() {
        super.onResume()
        renderUserProfile()
    }

    private fun renderUserProfile() {
        val user = FirebaseAuth.getInstance().currentUser
        val name = user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
            ?: "Explorer"
        val email = user?.email ?: "Signed in user"

        binding.tvSettingsName.text = name
        binding.tvSettingsEmail.text = email
        ImageHelper.loadAvatar(this, binding.ivSettingsAvatar)
    }

    private fun setupListeners() {
        binding.btnSettingsBack.setOnClickListener {
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        // Switches — use Snackbar for unobtrusive feedback
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            val msg = if (isChecked) "Dark mode enabled" else "Dark mode disabled"
            Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
        }

        binding.switchNarration.setOnCheckedChangeListener { _, isChecked ->
            val msg = if (isChecked) "Read-along narration enabled" else "Read-along narration disabled"
            Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
        }

        binding.switchSound.setOnCheckedChangeListener { _, isChecked ->
            val msg = if (isChecked) "Sound effects enabled" else "Sound effects disabled"
            Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
        }

        binding.btnSettingsLanguage.setOnClickListener {
            Toast.makeText(this, "Language selection coming soon!", Toast.LENGTH_SHORT).show()
        }

        binding.btnSettingsAbout.setOnClickListener {
            Toast.makeText(this, "AR StoryScape v1.0.0 — Final Year Project MVP", Toast.LENGTH_LONG).show()
        }

        binding.btnLogout.setOnClickListener {
            Snackbar.make(binding.root, "Logging out...", Snackbar.LENGTH_SHORT).show()

            // Sign out from Firebase
            FirebaseAuth.getInstance().signOut()

            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }
    }
}
