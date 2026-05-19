package com.wavvy.music.ui.activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.AnimationSet
import android.view.animation.ScaleAnimation
import androidx.appcompat.app.AppCompatActivity
import com.wavvy.music.R
import com.wavvy.music.databinding.ActivitySplashBinding

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Make it immersive
        window.decorView.systemUiVisibility = (
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        )
        window.statusBarColor = android.graphics.Color.TRANSPARENT

        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        startAnimations()
    }

    private fun startAnimations() {
        // Logo container: fade in + scale up
        val fadeIn = AlphaAnimation(0f, 1f).apply { duration = 800L }
        val scaleUp = ScaleAnimation(
            0.6f, 1f, 0.6f, 1f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        ).apply { duration = 800L }
        val logoAnim = AnimationSet(true).apply {
            addAnimation(fadeIn)
            addAnimation(scaleUp)
            fillAfter = true
        }

        // Made by fade in (delayed)
        val taglineFade = AlphaAnimation(0f, 1f).apply {
            duration = 600L
            startOffset = 700L
            fillAfter = true
        }

        binding.logoContainer.startAnimation(logoAnim)
        binding.tvMadeBy.startAnimation(taglineFade)

        // Navigate to correct destination after 2.5 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            val onboardingDone = getSharedPreferences("wavvy_prefs", android.content.Context.MODE_PRIVATE)
                .getBoolean("onboarding_done", false)
            val destination = if (onboardingDone) MainActivity::class.java
                             else OnboardingActivity::class.java
            startActivity(Intent(this, destination))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }, 2500L)
    }
}
