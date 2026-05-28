package com.example.storyscape.activities

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.example.storyscape.R
import com.example.storyscape.databinding.ActivityEditProfileBinding
import com.example.storyscape.network.ApiClient
import com.example.storyscape.network.UpdateProfileRequest
import com.example.storyscape.network.UpdateProfileResponse
import com.example.storyscape.utils.ImageHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private lateinit var auth: FirebaseAuth
    private var selectedGenre = "Fantasy"
    private var avatarChanged = false

    private val cropImageLauncher = registerForActivityResult(CropImageContract()) { result ->
        if (result.isSuccessful) {
            val croppedUri = result.uriContent
            if (croppedUri != null) {
                val saved = ImageHelper.saveAvatarFromUri(this, croppedUri)
                if (saved) {
                    avatarChanged = true
                    ImageHelper.loadAvatar(this, binding.imgEditAvatar)
                    Toast.makeText(this, "Avatar updated", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Could not update avatar", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            val cropError = result.error
            if (cropError != null) {
                Toast.makeText(this, "Crop failed: ${cropError.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            cropImageLauncher.launch(
                CropImageContractOptions(
                    uri = uri,
                    cropImageOptions = CropImageOptions(
                        guidelines = CropImageView.Guidelines.ON,
                        fixAspectRatio = true,
                        aspectRatioX = 1,
                        aspectRatioY = 1,
                        outputCompressFormat = Bitmap.CompressFormat.JPEG,
                        outputCompressQuality = 92
                    )
                )
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        prefillUserData()
        ImageHelper.loadAvatar(this, binding.imgEditAvatar)
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        ImageHelper.loadAvatar(this, binding.imgEditAvatar)
    }

    private fun prefillUserData() {
        val user = auth.currentUser

        if (user != null) {
            // Use real Firebase user data
            binding.etFullName.setText(user.displayName ?: "")
            binding.etEmail.setText(user.email ?: "")
            // Username defaults to first part of email until loaded from backend
            val defaultUsername = user.email?.split("@")?.firstOrNull() ?: ""
            binding.etUsername.setText(defaultUsername)
            binding.etBio.setText("")
        }

        // Optionally load richer profile (bio, username) from backend
        loadProfileFromBackend()
    }

    private fun loadProfileFromBackend() {
        ApiClient.getOrRefreshToken(false) { token ->
            ApiClient.apiService.getUserProfile().enqueue(object : Callback<com.example.storyscape.network.UserProfileResponse> {
                override fun onResponse(
                    call: Call<com.example.storyscape.network.UserProfileResponse>,
                    response: Response<com.example.storyscape.network.UserProfileResponse>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        val profile = response.body()!!.profile
                        // Only update fields if backend has real data
                        if (!profile.displayName.isNullOrEmpty()) {
                            binding.etFullName.setText(profile.displayName)
                        }
                        if (!profile.username.isNullOrEmpty()) {
                            binding.etUsername.setText(profile.username)
                        }
                        if (!profile.bio.isNullOrEmpty()) {
                            binding.etBio.setText(profile.bio)
                        }
                        if (!profile.favoriteGenre.isNullOrEmpty()) {
                            val genre = profile.favoriteGenre
                            selectedGenre = genre
                            when (genre) {
                                "Fantasy" -> selectGenreChip(binding.genreFantasy, binding.tvGenreFantasy, "Fantasy")
                                "Adventure" -> selectGenreChip(binding.genreAdventure, binding.tvGenreAdventure, "Adventure")
                                "Space" -> selectGenreChip(binding.genreSpace, binding.tvGenreSpace, "Space")
                                "Magic" -> selectGenreChip(binding.genreMagic, binding.tvGenreMagic, "Magic")
                            }
                        }
                    }
                }
                override fun onFailure(call: Call<com.example.storyscape.network.UserProfileResponse>, t: Throwable) {
                    // Firebase data already shown — fail silently
                }
            })
        }
    }

    private fun setupListeners() {
        // Back Navigation
        binding.btnEditProfileBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // Cancel Button
        binding.btnCancel.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // Save Button
        binding.btnSave.setOnClickListener {
            val fullName = binding.etFullName.text.toString().trim()
            val username = binding.etUsername.text.toString().trim()
            val bio = binding.etBio.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()

            if (fullName.isEmpty()) {
                Toast.makeText(this, "Name cannot be empty!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (username.isEmpty()) {
                Toast.makeText(this, "Username cannot be empty!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.btnSave.isEnabled = false
            binding.btnSave.text = "Saving..."

            val currentUser = auth.currentUser
            val emailChanged = email.isNotEmpty() && email != currentUser?.email

            if (emailChanged) {
                currentUser?.updateEmail(email)
                    ?.addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            updateProfileDetails(fullName, username, bio, email, selectedGenre)
                        } else {
                            binding.btnSave.isEnabled = true
                            binding.btnSave.text = "Save Changes"
                            val ex = task.exception
                            if (ex is com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
                                Toast.makeText(
                                    this@EditProfileActivity,
                                    "Security Alert: Please log out and log back in to change your email address.",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(
                                    this@EditProfileActivity,
                                    "Failed to update email: ${ex?.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
            } else {
                updateProfileDetails(fullName, username, bio, currentUser?.email, selectedGenre)
            }
        }

        // Change Avatar Button
        binding.btnChangePhoto.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        // Genre Chips Selection
        binding.genreFantasy.setOnClickListener {
            selectGenreChip(binding.genreFantasy, binding.tvGenreFantasy, "Fantasy")
        }
        binding.genreAdventure.setOnClickListener {
            selectGenreChip(binding.genreAdventure, binding.tvGenreAdventure, "Adventure")
        }
        binding.genreSpace.setOnClickListener {
            selectGenreChip(binding.genreSpace, binding.tvGenreSpace, "Space")
        }
        binding.genreMagic.setOnClickListener {
            selectGenreChip(binding.genreMagic, binding.tvGenreMagic, "Magic")
        }
    }

    private fun selectGenreChip(selectedLayout: View, selectedTextView: TextView, genre: String) {
        // Reset all chips
        binding.genreFantasy.setBackgroundResource(R.drawable.bg_chip_category)
        binding.tvGenreFantasy.setTextColor(resources.getColor(R.color.text_secondary, theme))
        binding.tvGenreFantasy.setTypeface(null, android.graphics.Typeface.NORMAL)

        binding.genreAdventure.setBackgroundResource(R.drawable.bg_chip_category)
        binding.tvGenreAdventure.setTextColor(resources.getColor(R.color.text_secondary, theme))
        binding.tvGenreAdventure.setTypeface(null, android.graphics.Typeface.NORMAL)

        binding.genreSpace.setBackgroundResource(R.drawable.bg_chip_category)
        binding.tvGenreSpace.setTextColor(resources.getColor(R.color.text_secondary, theme))
        binding.tvGenreSpace.setTypeface(null, android.graphics.Typeface.NORMAL)

        binding.genreMagic.setBackgroundResource(R.drawable.bg_chip_category)
        binding.tvGenreMagic.setTextColor(resources.getColor(R.color.text_secondary, theme))
        binding.tvGenreMagic.setTypeface(null, android.graphics.Typeface.NORMAL)

        // Select the clicked chip
        selectedLayout.setBackgroundResource(R.drawable.bg_chip_selected)
        selectedTextView.setTextColor(resources.getColor(R.color.white, theme))
        selectedTextView.setTypeface(null, android.graphics.Typeface.BOLD)

        selectedGenre = genre
    }

    private fun updateProfileDetails(
        fullName: String,
        username: String,
        bio: String,
        email: String?,
        favoriteGenre: String
    ) {
        val base64Avatar = if (avatarChanged) ImageHelper.getAvatarBase64(this) else null

        val profileUpdates = UserProfileChangeRequest.Builder()
            .setDisplayName(fullName)
            .build()
        auth.currentUser?.updateProfile(profileUpdates)
            ?.addOnCompleteListener {
                val request = UpdateProfileRequest(
                    displayName = fullName,
                    username = username,
                    bio = bio.ifEmpty { null },
                    avatarUrl = null,
                    email = email,
                    favoriteGenre = favoriteGenre,
                    base64Avatar = base64Avatar
                )
                ApiClient.getOrRefreshToken(true) { token ->
                    ApiClient.apiService.updateUserProfile(request)
                        .enqueue(object : Callback<UpdateProfileResponse> {
                            override fun onResponse(call: Call<UpdateProfileResponse>, response: Response<UpdateProfileResponse>) {
                                binding.btnSave.isEnabled = true
                                binding.btnSave.text = "Save Changes"
                                if (response.isSuccessful && response.body()?.success == true) {
                                    Toast.makeText(this@EditProfileActivity, "Profile updated successfully! ✅", Toast.LENGTH_SHORT).show()
                                    finish()
                                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                                } else {
                                    val err = response.errorBody()?.string() ?: "Sync failed"
                                    if (err.contains("Username is already taken")) {
                                        Toast.makeText(this@EditProfileActivity, "Error: Username is already taken!", Toast.LENGTH_LONG).show()
                                    } else if (err.contains("Email is already registered")) {
                                        Toast.makeText(this@EditProfileActivity, "Error: Email is already registered!", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(this@EditProfileActivity, "Error updating profile details: $err", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                            override fun onFailure(call: Call<UpdateProfileResponse>, t: Throwable) {
                                binding.btnSave.isEnabled = true
                                binding.btnSave.text = "Save Changes"
                                Toast.makeText(this@EditProfileActivity, "Profile name updated! (Backend offline)", Toast.LENGTH_SHORT).show()
                                finish()
                                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                            }
                        })
                }
            }
    }
}
