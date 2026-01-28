package com.example.a0209

import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.view.animation.Animation
import android.view.animation.ScaleAnimation
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.a0209.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var isVADOn = false
    private var isAISpeaking = false
    private var isSpeaking = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupBottomNav()
        setupRoleSelector()
    }

    private fun setupUI() {
        binding.vadBtn.setOnClickListener {
            toggleVAD()
        }

        binding.statusDot.setBackgroundResource(R.drawable.status_dot_offline)
        binding.statusText.text = "停止守望"

        binding.bottomNavigation.selectedItemId = R.id.nav_home
    }

    private fun setupBottomNav() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            // --- 核心修复：切换页面时隐藏键盘 ---
            hideKeyboard()

            binding.homeContent.visibility = View.GONE
            binding.layoutSettings.root.visibility = View.GONE
            binding.layoutProfile.root.visibility = View.GONE
            binding.header.visibility = View.GONE

            when (item.itemId) {
                R.id.nav_home -> {
                    binding.homeContent.visibility = View.VISIBLE
                    binding.header.visibility = View.VISIBLE
                    true
                }
                R.id.nav_settings -> {
                    binding.layoutSettings.root.visibility = View.VISIBLE
                    true
                }
                R.id.nav_profile -> {
                    binding.layoutProfile.root.visibility = View.VISIBLE
                    true
                }
                else -> false
            }
        }
    }

    // --- 隐藏键盘的工具方法 ---
    private fun hideKeyboard() {
        val view = this.currentFocus
        if (view != null) {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(view.windowToken, 0)
            // 清除焦点，防止再次切回该页面时焦点仍然在 EditText 上触发键盘
            view.clearFocus()
        }
    }

    private fun setupRoleSelector() {
        val roles = arrayOf("👩‍⚕️ 热心大姐", "👨‍⚕️ 沉稳大哥", "🎨 自定义声音")
        val adapter = ArrayAdapter(this, R.layout.spinner_item_selected, roles)
        adapter.setDropDownViewResource(R.layout.spinner_item_dropdown)
        binding.layoutSettings.settingsRoleSelector.adapter = adapter
    }

    private fun toggleVAD() {
        isVADOn = !isVADOn
        updateUIState()

        if (isVADOn) {
            startVoiceInteraction()
        } else {
            stopVoiceInteraction()
        }
    }

    private fun updateUIState() {
        if (isVADOn) {
            binding.statusDot.setBackgroundResource(R.drawable.status_dot_online)
            binding.statusText.text = "守望中"
            binding.statusText.alpha = 1.0f

            binding.vadBtn.supportBackgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.white))
            binding.vadBtn.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.black))
            binding.hintText.text = "我在听..."
            binding.hintText.alpha = 1.0f
        } else {
            binding.statusDot.setBackgroundResource(R.drawable.status_dot_offline)
            binding.statusText.text = "停止守望"
            binding.statusText.alpha = 0.7f

            binding.vadBtn.supportBackgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.glass_white))
            binding.vadBtn.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.white))
            binding.hintText.text = "点击开始对话"
            binding.hintText.alpha = 0.5f
        }
        updateOrbState()
    }

    private fun updateOrbState() {
        val orbColor = when {
            isAISpeaking -> R.color.orb_speaking
            isSpeaking -> R.color.orb_active
            else -> R.color.orb_idle
        }
        binding.orb.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, orbColor))

        if (isSpeaking || isAISpeaking) {
            startOrbAnimation()
        } else {
            binding.orb.clearAnimation()
        }
    }

    private fun startOrbAnimation() {
        val anim = ScaleAnimation(
            1.0f, 1.2f, 1.0f, 1.2f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        ).apply {
            duration = 500
            repeatMode = Animation.REVERSE
            repeatCount = Animation.INFINITE
        }
        binding.orb.startAnimation(anim)
    }

    private fun startVoiceInteraction() {
        Toast.makeText(this, "进入守望模式", Toast.LENGTH_SHORT).show()

        binding.root.postDelayed({
            if (isVADOn) {
                isSpeaking = true
                updateOrbState()

                binding.root.postDelayed({
                    if (isVADOn) {
                        isSpeaking = false
                        isAISpeaking = true
                        updateOrbState()
                    }
                }, 2000)
            }
        }, 1000)
    }

    private fun stopVoiceInteraction() {
        isSpeaking = false
        isAISpeaking = false
        updateOrbState()
    }
}