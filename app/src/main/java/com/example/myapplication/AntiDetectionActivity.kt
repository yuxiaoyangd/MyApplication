package com.example.myapplication

import android.app.Activity
import android.os.Bundle
import android.widget.*

class AntiDetectionActivity : Activity() {

    private lateinit var switchAntiDetection: Switch
    private lateinit var radioGroupHumanization: RadioGroup
    private lateinit var radioLow: RadioButton
    private lateinit var radioMedium: RadioButton
    private lateinit var radioHigh: RadioButton
    private lateinit var seekBarDailyLimit: SeekBar
    private lateinit var textDailyLimit: TextView
    private lateinit var textViewStatus: TextView
    private lateinit var buttonSave: Button
    private lateinit var buttonReset: Button

    private val antiDetectionManager = AntiDetectionManager.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_anti_detection)

        initViews()
        setupClickListeners()
        loadCurrentSettings()
        updateStatus()
    }

    private fun initViews() {
        switchAntiDetection = findViewById(R.id.switchAntiDetection)
        radioGroupHumanization = findViewById(R.id.radioGroupHumanization)
        radioLow = findViewById(R.id.radioLow)
        radioMedium = findViewById(R.id.radioMedium)
        radioHigh = findViewById(R.id.radioHigh)
        seekBarDailyLimit = findViewById(R.id.seekBarDailyLimit)
        textDailyLimit = findViewById(R.id.textDailyLimit)
        textViewStatus = findViewById(R.id.textViewStatus)
        buttonSave = findViewById(R.id.buttonSave)
        buttonReset = findViewById(R.id.buttonReset)
    }

    private fun setupClickListeners() {
        // SeekBar变化监听
        seekBarDailyLimit.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val limit = progress.coerceAtLeast(10) // 最小10次
                textDailyLimit.text = "${limit}次"
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // 保存按钮
        buttonSave.setOnClickListener {
            saveSettings()
        }

        // 重置统计按钮
        buttonReset.setOnClickListener {
            resetStats()
        }

        // 开关变化监听
        switchAntiDetection.setOnCheckedChangeListener { _, isChecked ->
            // 启用/禁用时更新其他控件状态
            radioGroupHumanization.isEnabled = isChecked
            radioLow.isEnabled = isChecked
            radioMedium.isEnabled = isChecked
            radioHigh.isEnabled = isChecked
            seekBarDailyLimit.isEnabled = isChecked
        }
    }

    private fun loadCurrentSettings() {
        // 这里可以从SharedPreferences加载设置
        // 目前使用默认值
        switchAntiDetection.isChecked = true
        radioMedium.isChecked = true
        seekBarDailyLimit.progress = 50
        textDailyLimit.text = "50次"
    }

    private fun saveSettings() {
        val isEnabled = switchAntiDetection.isChecked
        
        val humanizationLevel = when {
            radioLow.isChecked -> AntiDetectionManager.HumanizationLevel.LOW
            radioMedium.isChecked -> AntiDetectionManager.HumanizationLevel.MEDIUM
            radioHigh.isChecked -> AntiDetectionManager.HumanizationLevel.HIGH
            else -> AntiDetectionManager.HumanizationLevel.MEDIUM
        }
        
        val dailyLimit = seekBarDailyLimit.progress.coerceAtLeast(10)
        
        // 应用设置到反检测管理器
        antiDetectionManager.setAntiDetectionConfig(isEnabled, humanizationLevel, dailyLimit)
        
        // 同时应用到无障碍服务
        val accessibilityService = MyAccessibilityService.getInstance()
        accessibilityService?.setAntiDetectionConfig(isEnabled, humanizationLevel, dailyLimit)
        
        // 保存到SharedPreferences
        val sharedPrefs = getSharedPreferences("anti_detection", MODE_PRIVATE)
        with(sharedPrefs.edit()) {
            putBoolean("enabled", isEnabled)
            putString("level", humanizationLevel.name)
            putInt("daily_limit", dailyLimit)
            apply()
        }
        
        Toast.makeText(this, "设置已保存", Toast.LENGTH_SHORT).show()
        updateStatus()
    }

    private fun resetStats() {
        antiDetectionManager.resetDailyStats()
        Toast.makeText(this, "每日统计已重置", Toast.LENGTH_SHORT).show()
        updateStatus()
    }

    private fun updateStatus() {
        val accessibilityService = MyAccessibilityService.getInstance()
        val statusText = if (accessibilityService != null) {
            accessibilityService.getAntiDetectionStatus()
        } else {
            "无障碍服务未启用\n无法获取详细状态信息"
        }
        textViewStatus.text = statusText
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    companion object {
        /**
         * 从SharedPreferences加载设置并应用到系统
         */
        fun loadAndApplySettings(activity: Activity) {
            val sharedPrefs = activity.getSharedPreferences("anti_detection", Activity.MODE_PRIVATE)
            
            val isEnabled = sharedPrefs.getBoolean("enabled", true)
            val levelName = sharedPrefs.getString("level", "MEDIUM") ?: "MEDIUM"
            val dailyLimit = sharedPrefs.getInt("daily_limit", 50)
            
            val level = try {
                AntiDetectionManager.HumanizationLevel.valueOf(levelName)
            } catch (e: Exception) {
                AntiDetectionManager.HumanizationLevel.MEDIUM
            }
            
            // 应用设置
            AntiDetectionManager.getInstance().setAntiDetectionConfig(isEnabled, level, dailyLimit)
            MyAccessibilityService.getInstance()?.setAntiDetectionConfig(isEnabled, level, dailyLimit)
        }
    }
}
