package com.example.storyscape

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.storyscape.activities.HomeActivity

/**
 * MainActivity is kept for backwards-compatibility.
 * It immediately redirects to HomeActivity which is the true home screen.
 */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }
}