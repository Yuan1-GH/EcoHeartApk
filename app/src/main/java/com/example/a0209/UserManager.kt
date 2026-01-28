package com.example.a0209

import android.content.Context
import android.content.SharedPreferences

class UserManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

    /**
     * 注册新用户
     * 返回 true 表示注册成功，false 表示用户已存在
     */
    fun register(username: String, password: String): Boolean {
        if (prefs.contains(username)) {
            return false
        }
        prefs.edit().putString(username, password).apply()
        return true
    }

    /**
     * 验证登录
     */
    fun login(username: String, password: String): Boolean {
        val storedPassword = prefs.getString(username, null)
        return storedPassword != null && storedPassword == password
    }

    /**
     * 保存当前登录的用户状态（可选，方便自动登录）
     */
    fun setCurrentUser(username: String?) {
        prefs.edit().putString("current_logged_in_user", username).apply()
    }

    fun getCurrentUser(): String? {
        return prefs.getString("current_logged_in_user", null)
    }
}