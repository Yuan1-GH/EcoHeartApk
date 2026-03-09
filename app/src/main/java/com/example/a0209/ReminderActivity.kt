package com.example.a0209

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.a0209.databinding.ActivityReminderBinding
import java.util.Calendar
import java.util.Locale

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class ReminderActivity : AppCompatActivity() {
    private lateinit var binding: ActivityReminderBinding
    private lateinit var dbHelper: ReminderDbHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReminderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = ReminderDbHelper(this)
        dbHelper.initDemoPolicies()

        binding.btnBack.setOnClickListener { finish() }

        setupReminderUI()
        setupSimulationButtons()
    }
    
    private fun setupSimulationButtons() {
        binding.btnSimulatePir.setOnClickListener {
            processTrigger("PIR", "active", "走廊")
        }

        binding.btnSimulateFall.setOnClickListener {
            processTrigger("FALL", "detected", "卧室")
        }
    }

    private fun processTrigger(type: String, status: String, loc: String) {
        val result = dbHelper.handleSensorTrigger(type, status, loc)
        when (result) {
            null -> Toast.makeText(this, "未配置此策略", Toast.LENGTH_SHORT).show()
            "COOLING" -> Toast.makeText(this, "该传感器处于冷却期，请稍后再试", Toast.LENGTH_SHORT).show()
            else -> {
                val aiResponse = if (type == "PIR") "您好，是在去喝水吗？注意脚下。" else "哎呀！您没事吧？我已经通知家属了，请先别乱动！"
                
                sendNotification(
                    if (type == "FALL") "⚠️ 紧急安全警报" else "温馨关怀",
                    "安心守望提醒您：$aiResponse"
                )
                Toast.makeText(this, "模拟触发成功：$aiResponse", Toast.LENGTH_LONG).show()
            }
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

    private fun setupReminderUI() {
        binding.etReminderTime.setOnClickListener {
            val calendar = Calendar.getInstance()
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val minute = calendar.get(Calendar.MINUTE)
            TimePickerDialog(this, { _, selectedHour, selectedMinute ->
                val timeString = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute)
                binding.etReminderTime.setText(timeString)
            }, hour, minute, true).show()
        }

        binding.btnAddReminder.setOnClickListener {
            val taskName = binding.etReminderTask.text.toString().trim()
            val remindTime = binding.etReminderTime.text.toString().trim()
            if (taskName.isNotEmpty() && remindTime.isNotEmpty()) {
                dbHelper.addTask(taskName, remindTime)
                Toast.makeText(this, "已添加任务: [$taskName]，计划时间: $remindTime", Toast.LENGTH_SHORT).show()
                binding.etReminderTask.text.clear()
                binding.etReminderTime.text.clear()
                hideKeyboard()
                updateTaskListUI()
            } else {
                Toast.makeText(this, "请输入任务名称和提醒时间", Toast.LENGTH_SHORT).show()
            }
        }
        updateTaskListUI()
    }

    private fun updateTaskListUI() {
        binding.llTaskList.removeAllViews()
        val tasks = dbHelper.getAllReminders()
        
        if (tasks.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "暂无任务"
                setTextColor(ContextCompat.getColor(this@ReminderActivity, R.color.white))
                alpha = 0.5f
                setPadding(0, 20, 0, 20)
                gravity = Gravity.CENTER
            }
            binding.llTaskList.addView(emptyTv)
            return
        }
        
        for (task in tasks) {
            val taskView = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 10, 0, 10) }
                setPadding(30, 30, 30, 30)
                background = ContextCompat.getDrawable(this@ReminderActivity, R.drawable.bg_message_user)
                
                val tvInfo = TextView(this@ReminderActivity).apply {
                    text = "${task.taskName} - ${task.remindTime}"
                    setTextColor(ContextCompat.getColor(this@ReminderActivity, R.color.white))
                    textSize = 16f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                
                val tvDelete = TextView(this@ReminderActivity).apply {
                    text = "删除"
                    setTextColor(ContextCompat.getColor(this@ReminderActivity, android.R.color.holo_red_light))
                    textSize = 16f
                    setPadding(20, 0, 0, 0)
                    setOnClickListener {
                        dbHelper.deleteTask(task.id)
                        updateTaskListUI()
                    }
                }
                
                addView(tvInfo)
                addView(tvDelete)
            }
            binding.llTaskList.addView(taskView)
        }
    }

    private fun hideKeyboard() {
        val view = this.currentFocus
        if (view != null) {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
        }
    }
}