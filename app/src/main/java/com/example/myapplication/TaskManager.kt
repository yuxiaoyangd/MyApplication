package com.example.myapplication

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.text.SimpleDateFormat
import java.util.*

/**
 * 定时任务数据类
 */
data class ScheduledTask(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val executeTime: String, // 格式: HH:mm 或 yyyy-MM-dd HH:mm
    val commands: List<TaskCommand>,
    val isRepeating: Boolean = false, // 是否每天重复
    var isEnabled: Boolean = true,
    var lastExecuted: Long = 0
)

/**
 * 任务命令数据类
 */
data class TaskCommand(
    val type: CommandType,
    val params: Map<String, String>,
    val delay: Long = 0 // 执行前延迟时间（毫秒）
)

/**
 * 命令类型枚举
 */
enum class CommandType {
    CLICK,          // 点击坐标
    CLICK_TEXT,     // 点击包含指定文字的元素
    SWIPE,          // 滑动手势
    OPEN_APP,       // 打开应用
    WAIT,           // 等待
    BACK,           // 返回键
    HOME,           // Home键
    SCROLL_DOWN,    // 向下滚动
    SCROLL_UP,      // 向上滚动
    INPUT_TEXT      // 输入文字
}

/**
 * 定时任务管理器
 */
class TaskManager private constructor() {
    companion object {
        private const val TAG = "TaskManager"
        
        @Volatile
        private var INSTANCE: TaskManager? = null
        
        fun getInstance(): TaskManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: TaskManager().also { INSTANCE = it }
            }
        }
    }
    
    private val tasks = mutableListOf<ScheduledTask>()
    private val handler = Handler(Looper.getMainLooper())
    private var isRunning = false
    private val checkInterval = 30 * 1000L // 30秒检查一次
    
    private val checkRunnable = object : Runnable {
        override fun run() {
            if (isRunning) {
                checkAndExecuteTasks()
                handler.postDelayed(this, checkInterval)
            }
        }
    }
    
    /**
     * 启动任务管理器
     */
    fun start() {
        if (!isRunning) {
            isRunning = true
            handler.post(checkRunnable)
            Log.d(TAG, "任务管理器已启动")
        }
    }
    
    /**
     * 停止任务管理器
     */
    fun stop() {
        isRunning = false
        handler.removeCallbacks(checkRunnable)
        Log.d(TAG, "任务管理器已停止")
    }
    
    /**
     * 添加定时任务
     */
    fun addTask(task: ScheduledTask) {
        tasks.add(task)
        Log.d(TAG, "添加任务: ${task.name}, 执行时间: ${task.executeTime}")
    }
    
    /**
     * 删除任务
     */
    fun removeTask(taskId: String) {
        tasks.removeAll { it.id == taskId }
        Log.d(TAG, "删除任务: $taskId")
    }
    
    /**
     * 获取所有任务
     */
    fun getAllTasks(): List<ScheduledTask> {
        return tasks.toList()
    }
    
    /**
     * 根据ID获取任务
     */
    fun getTaskById(taskId: String): ScheduledTask? {
        return tasks.find { it.id == taskId }
    }
    
    /**
     * 更新任务
     */
    fun updateTask(updatedTask: ScheduledTask) {
        val index = tasks.indexOfFirst { it.id == updatedTask.id }
        if (index != -1) {
            tasks[index] = updatedTask
            Log.d(TAG, "任务已更新: ${updatedTask.name}")
        }
    }
    
    /**
     * 启用/禁用任务
     */
    fun toggleTask(taskId: String, enabled: Boolean) {
        tasks.find { it.id == taskId }?.isEnabled = enabled
    }
    
    /**
     * 检查并执行到期的任务
     */
    private fun checkAndExecuteTasks() {
        val currentTime = System.currentTimeMillis()
        val calendar = Calendar.getInstance()
        
        tasks.filter { it.isEnabled }.forEach { task ->
            if (shouldExecuteTask(task, currentTime, calendar)) {
                executeTask(task)
                task.lastExecuted = currentTime
            }
        }
    }
    
    /**
     * 判断任务是否应该执行
     */
    private fun shouldExecuteTask(task: ScheduledTask, currentTime: Long, calendar: Calendar): Boolean {
        try {
            val timeFormat = if (task.executeTime.contains("-")) {
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            } else {
                SimpleDateFormat("HH:mm", Locale.getDefault())
            }
            
            val targetTime = if (task.executeTime.contains("-")) {
                timeFormat.parse(task.executeTime)?.time ?: return false
            } else {
                // 今天的指定时间
                val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val fullTimeStr = "$todayStr ${task.executeTime}"
                val fullTimeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                fullTimeFormat.parse(fullTimeStr)?.time ?: return false
            }
            
            // 检查是否在执行时间窗口内（允许30秒误差）
            val timeDiff = Math.abs(currentTime - targetTime)
            val isInTimeWindow = timeDiff <= checkInterval
            
            // 如果是重复任务，检查今天是否已经执行过
            if (task.isRepeating) {
                val lastExecutedCalendar = Calendar.getInstance().apply { timeInMillis = task.lastExecuted }
                val currentCalendar = Calendar.getInstance().apply { timeInMillis = currentTime }
                val isSameDay = lastExecutedCalendar.get(Calendar.DAY_OF_YEAR) == currentCalendar.get(Calendar.DAY_OF_YEAR) &&
                               lastExecutedCalendar.get(Calendar.YEAR) == currentCalendar.get(Calendar.YEAR)
                return isInTimeWindow && !isSameDay
            }
            
            return isInTimeWindow && task.lastExecuted == 0L
            
        } catch (e: Exception) {
            Log.e(TAG, "解析任务时间失败: ${task.executeTime}", e)
            return false
        }
    }
    
    /**
     * 执行任务
     */
    private fun executeTask(task: ScheduledTask) {
        Log.d(TAG, "开始执行任务: ${task.name}")
        
        val accessibilityService = MyAccessibilityService.getInstance()
        if (accessibilityService == null) {
            Log.e(TAG, "无障碍服务未启用，无法执行任务: ${task.name}")
            return
        }
        
        // 在新线程中执行任务命令序列
        Thread {
            try {
                task.commands.forEach { command ->
                    if (command.delay > 0) {
                        Thread.sleep(command.delay)
                    }
                    
                    when (command.type) {
                        CommandType.CLICK -> {
                            val x = command.params["x"]?.toFloat() ?: 0f
                            val y = command.params["y"]?.toFloat() ?: 0f
                            accessibilityService.click(x, y)
                        }
                        
                        CommandType.CLICK_TEXT -> {
                            val text = command.params["text"] ?: ""
                            // 使用智能点击文本功能，提高成功率
                            val success = accessibilityService.smartClickByText(text)
                            if (!success) {
                                Log.w(TAG, "智能点击文本失败: $text")
                            }
                        }
                        
                        CommandType.SWIPE -> {
                            val startX = command.params["startX"]?.toFloat() ?: 0f
                            val startY = command.params["startY"]?.toFloat() ?: 0f
                            val endX = command.params["endX"]?.toFloat() ?: 0f
                            val endY = command.params["endY"]?.toFloat() ?: 0f
                            val duration = command.params["duration"]?.toLong() ?: 500L
                            accessibilityService.swipe(startX, startY, endX, endY, duration)
                        }
                        
                        CommandType.OPEN_APP -> {
                            val packageName = command.params["package"] ?: ""
                            accessibilityService.openApp(packageName)
                        }
                        
                        CommandType.WAIT -> {
                            val waitTime = command.params["time"]?.toLong() ?: 1000L
                            Thread.sleep(waitTime)
                        }
                        
                        CommandType.BACK -> {
                            accessibilityService.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
                        }
                        
                        CommandType.HOME -> {
                            accessibilityService.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)
                        }
                        
                        CommandType.SCROLL_DOWN -> {
                            accessibilityService.scrollDown()
                        }
                        
                        CommandType.SCROLL_UP -> {
                            accessibilityService.scrollUp()
                        }
                        
                        CommandType.INPUT_TEXT -> {
                            val text = command.params["text"] ?: ""
                            accessibilityService.inputText(text)
                        }
                    }
                    
                    // 命令间应用反检测随机延迟
                    val baseDelay = 500L
                    val randomizedDelay = AntiDetectionManager.getInstance().getRandomizedDelay(baseDelay)
                    Thread.sleep(randomizedDelay)
                }
                
                Log.d(TAG, "任务执行完成: ${task.name}")
                
            } catch (e: Exception) {
                Log.e(TAG, "执行任务失败: ${task.name}", e)
            }
        }.start()
    }
}
