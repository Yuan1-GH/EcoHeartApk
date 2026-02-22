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
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var isVADOn = false
    private var isAISpeaking = false
    private var isSpeaking = false

    private lateinit var dbHelper: ReminderDbHelper
    private val reminderHandler = Handler(Looper.getMainLooper())
    private val reminderRunnable = object : Runnable {
        override fun run() {
            checkReminders()
            reminderHandler.postDelayed(this, 30000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = ReminderDbHelper(this)

        setupUI()
        setupBottomNav()
        
        binding.layoutProfile.btnGoReminders.setOnClickListener {
            startActivity(Intent(this, ReminderActivity::class.java))
        }
        
        createNotificationChannel()
        requestNotificationPermission()
        
        reminderHandler.post(reminderRunnable)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "安心守望提醒"
            val descriptionText = "用于定时任务的通知"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel("REMINDER_CHANNEL", name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        reminderHandler.removeCallbacks(reminderRunnable)
        dbHelper.close()
    }

    private fun setupUI() {
        binding.vadBtn.setOnClickListener {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://nonlixiviated-kieran-endodermal.ngrok-free.dev"))
            startActivity(intent)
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
            binding.layoutProfile.root.visibility = View.GONE
            binding.header.visibility = View.GONE

            when (item.itemId) {
                R.id.nav_home -> {
                    binding.homeContent.visibility = View.VISIBLE
                    binding.header.visibility = View.VISIBLE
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

    private fun checkReminders() {
        val tasks = dbHelper.checkReminders()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        
        for (task in tasks) {
            val careMessage = "安心守望提醒您：${task.taskName}"
            
            sendNotification("定时提醒", careMessage)
            
            if (binding.bottomNavigation.selectedItemId == R.id.nav_home) {
                isAISpeaking = true
                updateOrbState()
                binding.root.postDelayed({
                    isAISpeaking = false
                    updateOrbState()
                }, 3000)
            }
            
            dbHelper.updateLastTriggeredDate(task.id, todayStr)
        }
    }

    private fun sendNotification(title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && 
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        
        val builder = NotificationCompat.Builder(this, "REMINDER_CHANNEL")
            .setSmallIcon(R.drawable.ic_mic)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(this)) {
            notify(System.currentTimeMillis().toInt(), builder.build())
        }
    }
}