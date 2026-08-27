package com.example.storyscape.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.storyscape.databinding.ActivityProfileBinding
import com.example.storyscape.network.ApiClient
import com.example.storyscape.network.UserProfileResponse
import com.example.storyscape.utils.ImageHelper
import com.google.firebase.auth.FirebaseAuth
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        loadFirebaseUserData()
        ImageHelper.loadAvatar(this, binding.ivProfileAvatar)

        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        loadFirebaseUserData()
        ImageHelper.loadAvatar(this, binding.ivProfileAvatar)
        loadProfileFromBackend()
    }

    // ── Load from Firebase Auth (always available instantly) ──────────────
    private fun loadFirebaseUserData() {
        val user = auth.currentUser
        if (user != null) {
            // Display name from Firebase
            val displayName = user.displayName ?: "Explorer"
            binding.tvProfileName.text = displayName

            // Email as subtitle until bio loads from backend
            binding.tvProfileSubtitle.text = user.email ?: "Explorer of Digital Worlds"
        }
    }

    // ── Load enriched profile from Node.js + PostgreSQL ──────────────────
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
                            // Prefer backend DB name over Firebase name
                            val name = profile.displayName?.takeIf { it.isNotBlank() }
                                ?: auth.currentUser?.displayName
                                ?: "Explorer"
                            binding.tvProfileName.text = name
                            binding.tvProfileSubtitle.text = profile.bio ?: (auth.currentUser?.email ?: "Explorer of Digital Worlds")
                            binding.tvProfileHeaderXp.text = "${profile.xp ?: 0} XP"

                            val avatar = profile.avatarUrl
                            if (!avatar.isNullOrEmpty() && avatar.startsWith("/uploads/")) {
                                ImageHelper.downloadAndCacheAvatar(this@ProfileActivity, avatar) { success ->
                                    if (success) {
                                        runOnUiThread {
                                            ImageHelper.loadAvatar(this@ProfileActivity, binding.ivProfileAvatar)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // If fails silently, Firebase data already shown above
                }

                override fun onFailure(call: Call<UserProfileResponse>, t: Throwable) {
                    // Backend offline — Firebase data already shown, no crash
                }
            })
        }
    }

    private fun setupListeners() {
        // Settings Gear Icon
        binding.btnSettings.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        // Edit Profile Button
        binding.btnEditProfile.setOnClickListener {
            val intent = Intent(this, EditProfileActivity::class.java)
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        // Bottom Navigation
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
            val intent = Intent(this, RewardsActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }

        binding.navProfile.setOnClickListener {
            Toast.makeText(this, "Already on Profile", Toast.LENGTH_SHORT).show()
        }
    }
}
