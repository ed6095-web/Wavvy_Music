package com.wavvy.music.ui.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.wavvy.music.databinding.ActivitySettingsBinding
import com.wavvy.music.utils.SharedPrefsManager

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = android.graphics.Color.parseColor("#0A0A0A")
        window.navigationBarColor = android.graphics.Color.parseColor("#0A0A0A")

        loadCurrentSettings()

        binding.btnCloseSettings.setOnClickListener {
            onBackPressed()
        }

        binding.btnSaveSettings.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val genres = binding.etGenres.text.toString().trim()
            val singers = binding.etSingers.text.toString().trim()

            val profile = SharedPrefsManager.UserProfile(name, genres, singers)
            SharedPrefsManager.saveUserProfile(this, profile)

            Toast.makeText(this, "Profile Saved!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun loadCurrentSettings() {
        val profile = SharedPrefsManager.getUserProfile(this)
        if (profile != null) {
            binding.etName.setText(profile.name)
            binding.etGenres.setText(profile.genres)
            binding.etSingers.setText(profile.singers)
        }
    }
}
