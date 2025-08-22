package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import android.app.Activity
import android.widget.Switch
import java.util.regex.Pattern

class MainActivity : Activity() {

    private lateinit var editTextCommand: EditText
    private lateinit var buttonExecute: Button
    private lateinit var buttonOpenSettings: Button
    private lateinit var textViewStatus: TextView
    private lateinit var buttonTaskConfig: Button
    private lateinit var buttonTaskList: Button
    private lateinit var buttonAntiDetection: Button
    private lateinit var switchTrajectory: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        setupClickListeners()
        updateStatus()
        
        // 启动任务管理器
        TaskManager.getInstance().start()
        
        // 加载反检测设置
        AntiDetectionActivity.loadAndApplySettings(this)
    }

    private fun initViews() {
        editTextCommand = findViewById(R.id.editTextCommand)
        buttonExecute = findViewById(R.id.buttonExecute)
        buttonOpenSettings = findViewById(R.id.buttonOpenSettings)
        textViewStatus = findViewById(R.id.textViewStatus)
        buttonTaskConfig = findViewById(R.id.buttonTaskConfig)
        buttonTaskList = findViewById(R.id.buttonTaskList)
        buttonAntiDetection = findViewById(R.id.buttonAntiDetection)
        switchTrajectory = findViewById(R.id.switchTrajectory)
    }

    private fun setupClickListeners() {
        buttonExecute.setOnClickListener {
            executeCommand()
        }

        buttonOpenSettings.setOnClickListener {
            openAccessibilitySettings()
        }

        buttonTaskConfig.setOnClickListener {
            val intent = Intent(this, TaskConfigActivity::class.java)
            startActivity(intent)
        }

        buttonTaskList.setOnClickListener {
            val intent = Intent(this, TaskListActivity::class.java)
            startActivity(intent)
        }

        buttonAntiDetection.setOnClickListener {
            val intent = Intent(this, AntiDetectionActivity::class.java)
            startActivity(intent)
        }

        switchTrajectory.setOnCheckedChangeListener { _, isChecked ->
            val accessibilityService = MyAccessibilityService.getInstance()
            accessibilityService?.setTrajectoryDisplay(isChecked)
            showStatus(if (isChecked) "轨迹显示已启用" else "轨迹显示已禁用")
        }
    }

    private fun executeCommand() {
        val command = editTextCommand.text.toString().trim()
        
        if (command.isEmpty()) {
            showStatus(getString(R.string.status_error_format))
            return
        }

        val coordinates = parseCommand(command)
        if (coordinates == null) {
            showStatus(getString(R.string.status_error_format))
            return
        }

        val accessibilityService = MyAccessibilityService.getInstance()
        if (accessibilityService == null) {
            showStatus(getString(R.string.status_error_service))
            Toast.makeText(this, "请先开启无障碍服务", Toast.LENGTH_LONG).show()
            return
        }

        // 检查是否是增强版文本点击命令
        if (command.startsWith("增强点击") || command.startsWith("enhanced click")) {
            val textToClick = command.replace(Regex("^(增强点击|enhanced click)\\s+"), "")
            if (textToClick.isNotEmpty()) {
                val success = accessibilityService.enhancedClickByText(textToClick)
                showStatus(if (success) "增强点击成功: $textToClick" else "增强点击失败: $textToClick")
                editTextCommand.setText("")
                return
            }
        }
        
        // 检查是否是文本点击命令
        if (command.startsWith("点击文本") || command.startsWith("click text")) {
            val textToClick = command.replace(Regex("^(点击文本|click text)\\s+"), "")
            if (textToClick.isNotEmpty()) {
                val success = accessibilityService.smartClickByText(textToClick)
                showStatus(if (success) "文本点击成功: $textToClick" else "文本点击失败: $textToClick")
                editTextCommand.setText("")
                return
            }
        }
        
        // 点击测试命令
        if (command.startsWith("测试点击") || command.startsWith("test click")) {
            val parts = command.split("\\s+".toRegex())
            if (parts.size >= 3) {
                try {
                    val x = parts[1].toFloat()
                    val y = parts[2].toFloat()
                    val success = accessibilityService.testClick(x, y)
                    showStatus(if (success) "点击测试启动成功: ($x, $y)\n请查看Logcat日志了解详细结果" else "点击测试启动失败: ($x, $y)")
                    editTextCommand.setText("")
                    return
                } catch (e: NumberFormatException) {
                    showStatus("坐标格式错误，请使用：测试点击 X Y")
                    editTextCommand.setText("")
                    return
                }
            } else {
                showStatus("格式错误，请使用：测试点击 X Y")
                editTextCommand.setText("")
                return
            }
        }
        
        // 简单点击命令（绕过反检测）
        if (command.startsWith("简单点击") || command.startsWith("simple click")) {
            val parts = command.split("\\s+".toRegex())
            if (parts.size >= 3) {
                try {
                    val x = parts[1].toFloat()
                    val y = parts[2].toFloat()
                    val success = accessibilityService.simpleClick(x, y)
                    showStatus(if (success) "简单点击启动成功: ($x, $y)" else "简单点击启动失败: ($x, $y)")
                    editTextCommand.setText("")
                    return
                } catch (e: NumberFormatException) {
                    showStatus("坐标格式错误，请使用：简单点击 X Y")
                    editTextCommand.setText("")
                    return
                }
            }
        }
        
        // 当前屏幕调试命令
        if (command == "当前屏幕" || command == "current screen" || command == "屏幕信息") {
            val screenInfo = accessibilityService.debugCurrentScreen()
            showStatus(screenInfo)
            editTextCommand.setText("")
            return
        }
        
        // 调试命令：列出所有文本
        if (command == "调试文本" || command == "debug text" || command == "查看文本") {
            val allTexts = accessibilityService.debugListAllTexts()
            if (allTexts.isNotEmpty()) {
                // 显示前5个文本元素作为预览
                val preview = allTexts.take(5).joinToString("\n") { 
                    it.replace("  ", "").take(100) + if (it.length > 100) "..." else ""
                }
                showStatus("找到 ${allTexts.size} 个文本/可点击元素\n预览:\n$preview\n\n详情请查看Logcat日志")
            } else {
                showStatus("未找到任何文本元素，请检查无障碍服务是否正确配置")
            }
            editTextCommand.setText("")
            return
        }
        
        // 执行坐标点击
        accessibilityService.click(coordinates.first, coordinates.second)
        showStatus("执行点击: (${coordinates.first.toInt()}, ${coordinates.second.toInt()})")
        
        // 清空输入框
        editTextCommand.setText("")
    }

    /**
     * 解析点击命令
     * 支持格式：点击 X Y 或 click X Y
     */
    private fun parseCommand(command: String): Pair<Float, Float>? {
        try {
            // 匹配 "点击 数字 数字" 或 "click 数字 数字" 格式
            val patterns = listOf(
                "点击\\s+(\\d+)\\s+(\\d+)",
                "click\\s+(\\d+)\\s+(\\d+)"
            )
            
            for (patternStr in patterns) {
                val pattern = Pattern.compile(patternStr, Pattern.CASE_INSENSITIVE)
                val matcher = pattern.matcher(command)
                
                if (matcher.find()) {
                    val x = matcher.group(1)?.toFloat() ?: return null
                    val y = matcher.group(2)?.toFloat() ?: return null
                    return Pair(x, y)
                }
            }
            
            return null
        } catch (e: Exception) {
            return null
        }
    }

    private fun openAccessibilitySettings() {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
            Toast.makeText(this, "请找到并开启 \"点击助手\" 无障碍服务", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "无法打开设置页面", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showStatus(message: String) {
        textViewStatus.text = message
    }

    private fun updateStatus() {
        val service = MyAccessibilityService.getInstance()
        if (service != null) {
            showStatus("无障碍服务已启用，可以执行点击操作")
        } else {
            showStatus(getString(R.string.status_error_service))
        }
    }

    override fun onResume() {
        super.onResume()
        // 每次回到前台时更新状态
        updateStatus()
    }
}