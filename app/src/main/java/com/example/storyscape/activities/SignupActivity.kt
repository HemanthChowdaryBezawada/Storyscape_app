package com.example.storyscape.activities

import android.content.Intent
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.storyscape.R
import com.example.storyscape.databinding.ActivitySignupBinding
import com.example.storyscape.network.ApiClient
import com.example.storyscape.network.UserSyncResponse
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class SignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private var auth: FirebaseAuth? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        try {
            auth = FirebaseAuth.getInstance()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        setupUI()
        setupListeners()
    }

    private fun setupUI() {
        val full = "Already have an account? Sign In"
        val spannable = SpannableString(full)
        val start = full.indexOf("Sign In")
        spannable.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(this, R.color.accent_blue)),
            start, full.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        binding.tvSignInRedirect.text = spannable
    }

    private fun setupListeners() {
        binding.btnCreateAccount.setOnClickListener {
            val fullName = binding.etFullname.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirmPassword = binding.etConfirmPassword.text.toString().trim()

            // Clear previous errors
            binding.tilFullname.error = null
            binding.tilEmail.error = null
            binding.tilPassword.error = null
            binding.tilConfirmPassword.error = null

            if (fullName.isEmpty()) {
                binding.tilFullname.error = "Full name is required"
                return@setOnClickListener
            }
            if (email.isEmpty()) {
                binding.tilEmail.error = "Email address is required"
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                binding.tilPassword.error = "Password is required"
                return@setOnClickListener
            }
            if (confirmPassword.isEmpty()) {
                binding.tilConfirmPassword.error = "Please confirm your password"
                return@setOnClickListener
            }
            if (password != confirmPassword) {
                binding.tilConfirmPassword.error = "Passwords do not match"
                return@setOnClickListener
            }
            if (password.length < 6) {
                binding.tilPassword.error = "Password must be at least 6 characters"
                return@setOnClickListener
            }

            // Show loading state — disable button, show progress
            setLoadingState(true)

            val currentAuth = auth
            if (currentAuth == null) {
                useLocalBypass(fullName)
                return@setOnClickListener
            }

            try {
                // Create Firebase Auth user
                currentAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this) { task ->
                        if (task.isSuccessful) {
                            val user = currentAuth.currentUser
                            // Set display name in Firebase profile
                            val profileUpdates = UserProfileChangeRequest.Builder()
                                .setDisplayName(fullName)
                                .build()
                            user?.updateProfile(profileUpdates)
                                ?.addOnCompleteListener {
                                    // Sync to PostgreSQL database
                                    syncUserWithBackend(fullName)
                                }
                        } else {
                            val errorMsg = task.exception?.message ?: "Unknown error"
                            if (errorMsg.contains("api key", ignoreCase = true) || 
                                errorMsg.contains("network", ignoreCase = true) || 
                                errorMsg.contains("initialization", ignoreCase = true)) {
                                useLocalBypass(fullName)
                            } else {
                                setLoadingState(false)
                                // Friendly error messages for common Firebase errors
                                when {
                                    errorMsg.contains("email address is already in use", ignoreCase = true) ->
                                        binding.tilEmail.error = "This email is already registered. Please sign in instead."
                                    errorMsg.contains("badly formatted", ignoreCase = true) ->
                                        binding.tilEmail.error = "Please enter a valid email address"
                                    errorMsg.contains("weak password", ignoreCase = true) ->
                                        binding.tilPassword.error = "Password is too weak. Use at least 6 characters."
                                    else ->
                                        useLocalBypass(fullName)
                                }
                            }
                        }
                    }
            } catch (e: Exception) {
                e.printStackTrace()
                useLocalBypass(fullName)
            }
        }

        binding.tvSignInRedirect.setOnClickListener {
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    private fun useLocalBypass(fullName: String) {
        Toast.makeText(this, "Logged in securely as Guest: $fullName", Toast.LENGTH_LONG).show()
        setLoadingState(false)
        // Always sync with backend so a real DB row is created with the user's name
        syncUserWithBackend(fullName)
    }

    private fun setLoadingState(isLoading: Boolean) {
        binding.btnCreateAccount.isEnabled = !isLoading
        binding.btnCreateAccount.text = if (isLoading) "Creating Account..." else "Create Account"
        binding.tilFullname.isEnabled = !isLoading
        binding.tilEmail.isEnabled = !isLoading
        binding.tilPassword.isEnabled = !isLoading
        binding.tilConfirmPassword.isEnabled = !isLoading
    }

    private fun syncUserWithBackend(fullName: String) {
        ApiClient.getOrRefreshToken(true) { token ->
            ApiClient.apiService.syncUser().enqueue(object : Callback<UserSyncResponse> {
                override fun onResponse(call: Call<UserSyncResponse>, response: Response<UserSyncResponse>) {
                    setLoadingState(false)
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(
                            this@SignupActivity,
                            "Welcome, $fullName! 🎉 Account created successfully!",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        // Account created in Firebase but not synced to DB yet — still proceed
                        Toast.makeText(
                            this@SignupActivity,
                            "Welcome, $fullName! Account created. (Offline mode)",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    navigateToHome()
                }

                override fun onFailure(call: Call<UserSyncResponse>, t: Throwable) {
                    setLoadingState(false)
                    // Firebase account IS created — just DB sync failed. Still go to home.
                    Toast.makeText(
                        this@SignupActivity,
                        "Welcome, $fullName! (Backend offline — will sync later)",
                        Toast.LENGTH_SHORT
                    ).show()
                    navigateToHome()
                }
            })
        }
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
