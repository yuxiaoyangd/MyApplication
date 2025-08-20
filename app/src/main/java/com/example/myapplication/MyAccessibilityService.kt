package com.example.myapplication

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.util.Log

class MyAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "MyAccessibilityService"
        private var instance: MyAccessibilityService? = null

        fun getInstance(): MyAccessibilityService? {
            return instance
        }
    }
    
    private val antiDetectionManager = AntiDetectionManager.getInstance()
    private var trajectoryOverlay: TrajectoryOverlay? = null
    private var showTrajectory = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        trajectoryOverlay = TrajectoryOverlay(this)
        Log.d(TAG, "无障碍服务已连接")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 这里可以处理无障碍事件，本Demo不需要特殊处理
    }

    override fun onInterrupt() {
        Log.d(TAG, "无障碍服务被中断")
    }

    override fun onDestroy() {
        super.onDestroy()
        trajectoryOverlay?.hide()
        trajectoryOverlay = null
        instance = null
        Log.d(TAG, "无障碍服务已销毁")
    }

    /**
     * 执行点击操作（带反检测功能）
     * @param x 点击的X坐标
     * @param y 点击的Y坐标
     * @param useAntiDetection 是否使用反检测功能
     */
    fun click(x: Float, y: Float, useAntiDetection: Boolean = true) {
        if (!antiDetectionManager.shouldExecuteOperation()) {
            Log.d(TAG, "操作被反检测机制阻止")
            return
        }
        
        if (antiDetectionManager.needsCooldown()) {
            Log.d(TAG, "当前处于冷却期，跳过操作")
            return
        }
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            // 应用反检测：随机化坐标
            val (finalX, finalY) = if (useAntiDetection) {
                antiDetectionManager.getRandomizedCoordinates(x, y)
            } else {
                Pair(x, y)
            }
            
            val path = Path()
            path.moveTo(finalX, finalY)
            
            // 应用反检测：随机化点击持续时间
            val clickDuration = if (useAntiDetection) {
                antiDetectionManager.getRandomizedDelay(100).coerceIn(50, 300)
            } else {
                100L
            }
            
            val gestureBuilder = GestureDescription.Builder()
            val strokeDescription = GestureDescription.StrokeDescription(path, 0, clickDuration)
            gestureBuilder.addStroke(strokeDescription)
            
            val gesture = gestureBuilder.build()
            
            val result = dispatchGesture(gesture, object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    super.onCompleted(gestureDescription)
                    Log.d(TAG, "点击完成: 原坐标($x, $y) -> 实际坐标($finalX, $finalY)")
                    
                    // 显示点击轨迹
                    if (showTrajectory) {
                        trajectoryOverlay?.showClickTrajectory(finalX, finalY)
                    }
                    
                    // 执行随机人性化行为
                    executeRandomHumanBehavior()
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    super.onCancelled(gestureDescription)
                    Log.e(TAG, "点击被取消: ($finalX, $finalY)")
                }
            }, null)
            
            if (!result) {
                Log.e(TAG, "点击执行失败: ($finalX, $finalY)")
            }
        } else {
            Log.e(TAG, "Android版本过低，不支持手势操作")
        }
    }

    /**
     * 执行滑动手势（带反检测功能）
     * @param startX 起始X坐标
     * @param startY 起始Y坐标
     * @param endX 结束X坐标
     * @param endY 结束Y坐标
     * @param duration 滑动持续时间（毫秒）
     * @param useAntiDetection 是否使用反检测功能
     */
    fun swipe(startX: Float, startY: Float, endX: Float, endY: Float, duration: Long = 500, useAntiDetection: Boolean = true) {
        if (!antiDetectionManager.shouldExecuteOperation()) {
            Log.d(TAG, "滑动操作被反检测机制阻止")
            return
        }
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            val path = Path()
            
            if (useAntiDetection) {
                // 生成人性化的滑动路径
                val pathPoints = antiDetectionManager.generateHumanizedSwipePath(startX, startY, endX, endY)
                pathPoints.forEachIndexed { index, (x, y) ->
                    if (index == 0) {
                        path.moveTo(x, y)
                    } else {
                        path.lineTo(x, y)
                    }
                }
            } else {
                path.moveTo(startX, startY)
                path.lineTo(endX, endY)
            }
            
            // 应用反检测：随机化滑动持续时间
            val finalDuration = if (useAntiDetection) {
                antiDetectionManager.getRandomizedSwipeDuration(duration)
            } else {
                duration
            }
            
            val gestureBuilder = GestureDescription.Builder()
            val strokeDescription = GestureDescription.StrokeDescription(path, 0, finalDuration)
            gestureBuilder.addStroke(strokeDescription)
            
            val gesture = gestureBuilder.build()
            
            val result = dispatchGesture(gesture, object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    super.onCompleted(gestureDescription)
                    Log.d(TAG, "滑动完成: ($startX, $startY) -> ($endX, $endY), 持续时间: ${finalDuration}ms")
                    
                    // 显示滑动轨迹
                    if (showTrajectory && useAntiDetection) {
                        val pathPoints = antiDetectionManager.generateHumanizedSwipePath(startX, startY, endX, endY)
                        trajectoryOverlay?.showSwipeTrajectory(pathPoints)
                    } else if (showTrajectory) {
                        val pathPoints = listOf(Pair(startX, startY), Pair(endX, endY))
                        trajectoryOverlay?.showSwipeTrajectory(pathPoints)
                    }
                    
                    // 执行随机人性化行为
                    executeRandomHumanBehavior()
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    super.onCancelled(gestureDescription)
                    Log.e(TAG, "滑动被取消: ($startX, $startY) -> ($endX, $endY)")
                }
            }, null)
            
            if (!result) {
                Log.e(TAG, "滑动执行失败: ($startX, $startY) -> ($endX, $endY)")
            }
        }
    }

    /**
     * 向下滚动
     */
    fun scrollDown() {
        val displayMetrics = resources.displayMetrics
        val screenHeight = displayMetrics.heightPixels
        val screenWidth = displayMetrics.widthPixels
        
        val startY = screenHeight * 0.7f
        val endY = screenHeight * 0.3f
        val centerX = screenWidth * 0.5f
        
        swipe(centerX, startY, centerX, endY, 800)
    }

    /**
     * 向上滚动
     */
    fun scrollUp() {
        val displayMetrics = resources.displayMetrics
        val screenHeight = displayMetrics.heightPixels
        val screenWidth = displayMetrics.widthPixels
        
        val startY = screenHeight * 0.3f
        val endY = screenHeight * 0.7f
        val centerX = screenWidth * 0.5f
        
        swipe(centerX, startY, centerX, endY, 800)
    }

    /**
     * 根据文本内容点击元素（改进版）
     * @param text 要查找的文本内容
     * @param exactMatch 是否精确匹配（默认false，支持模糊匹配）
     * @param timeout 查找超时时间（毫秒）
     */
    fun clickByText(text: String, exactMatch: Boolean = false, timeout: Long = 3000): Boolean {
        Log.d(TAG, "开始查找文本: '$text', 精确匹配: $exactMatch")
        
        val startTime = System.currentTimeMillis()
        
        // 重试机制，因为有些元素可能需要时间加载
        while (System.currentTimeMillis() - startTime < timeout) {
            val rootNode = rootInActiveWindow
            if (rootNode != null) {
                val targetNodes = findNodesByText(rootNode, text, exactMatch)
                
                if (targetNodes.isNotEmpty()) {
                    // 优先选择可点击的节点
                    val clickableNode = targetNodes.find { it.isClickable }
                    val selectedNode = clickableNode ?: targetNodes[0]
                    
                    val rect = android.graphics.Rect()
                    selectedNode.getBoundsInScreen(rect)
                    
                    val centerX = rect.centerX().toFloat()
                    val centerY = rect.centerY().toFloat()
                    
                    Log.d(TAG, "找到目标文本: '$text', 节点信息: clickable=${selectedNode.isClickable}, bounds=$rect")
                    
                    // 如果节点不可点击，尝试点击父节点
                    if (!selectedNode.isClickable) {
                        val clickableParent = findClickableParent(selectedNode)
                        if (clickableParent != null) {
                            val parentRect = android.graphics.Rect()
                            clickableParent.getBoundsInScreen(parentRect)
                            click(parentRect.centerX().toFloat(), parentRect.centerY().toFloat())
                            Log.d(TAG, "通过父节点点击文本: $text")
                            return true
                        }
                    }
                    
                    click(centerX, centerY)
                    Log.d(TAG, "通过文本点击成功: $text at ($centerX, $centerY)")
                    return true
                }
                
                rootNode.recycle()
            }
            
            // 短暂等待后重试
            Thread.sleep(200)
        }
        
        Log.w(TAG, "未找到包含文本的元素: $text (超时 ${timeout}ms)")
        return false
    }

    /**
     * 查找包含指定文本的节点（改进版）
     */
    private fun findNodesByText(node: AccessibilityNodeInfo, text: String, exactMatch: Boolean = false): List<AccessibilityNodeInfo> {
        val result = mutableListOf<AccessibilityNodeInfo>()
        
        try {
            // 检查当前节点
            val nodeText = node.text?.toString() ?: ""
            val contentDescription = node.contentDescription?.toString() ?: ""
            val className = node.className?.toString() ?: ""
            
            // 文本匹配逻辑
            val textMatches = if (exactMatch) {
                nodeText.equals(text, ignoreCase = true) || 
                contentDescription.equals(text, ignoreCase = true)
            } else {
                nodeText.contains(text, ignoreCase = true) || 
                contentDescription.contains(text, ignoreCase = true)
            }
            
            if (textMatches) {
                // 不仅限于可点击的节点，也收集不可点击的节点
                result.add(node)
                Log.d(TAG, "找到匹配文本节点: text='$nodeText', desc='$contentDescription', clickable=${node.isClickable}, class=$className")
            }
            
            // 递归检查子节点
            for (i in 0 until node.childCount) {
                val childNode = node.getChild(i)
                if (childNode != null) {
                    try {
                        result.addAll(findNodesByText(childNode, text, exactMatch))
                    } finally {
                        childNode.recycle()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "查找文本节点时出错", e)
        }
        
        return result
    }
    
    /**
     * 查找可点击的父节点
     */
    private fun findClickableParent(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var parent = node.parent
        while (parent != null) {
            if (parent.isClickable) {
                Log.d(TAG, "找到可点击的父节点: ${parent.className}")
                return parent
            }
            val nextParent = parent.parent
            parent.recycle()
            parent = nextParent
        }
        return null
    }

    /**
     * 打开指定应用
     * @param packageName 应用包名，如果为空则尝试通过应用名称查找
     */
    fun openApp(packageName: String): Boolean {
        return try {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                Log.d(TAG, "打开应用: $packageName")
                true
            } else {
                Log.e(TAG, "无法找到应用: $packageName")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "打开应用失败: $packageName", e)
            false
        }
    }

    /**
     * 输入文本（需要当前有焦点的输入框）
     */
    fun inputText(text: String): Boolean {
        val rootNode = rootInActiveWindow ?: return false
        
        val inputNode = findEditTextNode(rootNode)
        if (inputNode != null && inputNode.isEditable) {
            val arguments = android.os.Bundle()
            arguments.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
            val result = inputNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
            inputNode.recycle()
            Log.d(TAG, "输入文本: $text, 结果: $result")
            return result
        }
        
        Log.w(TAG, "未找到可编辑的输入框")
        return false
    }

    /**
     * 查找EditText节点
     */
    private fun findEditTextNode(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable && node.isFocused) {
            return node
        }
        
        for (i in 0 until node.childCount) {
            val childNode = node.getChild(i)
            if (childNode != null) {
                val result = findEditTextNode(childNode)
                if (result != null) {
                    childNode.recycle()
                    return result
                }
                childNode.recycle()
            }
        }
        
        return null
    }

    /**
     * 根据应用名称获取包名
     */
    fun getPackageNameByAppName(appName: String): String? {
        val pm = packageManager
        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        
        for (packageInfo in packages) {
            val label = pm.getApplicationLabel(packageInfo).toString()
            if (label.contains(appName, ignoreCase = true)) {
                return packageInfo.packageName
            }
        }
        return null
    }

    /**
     * 执行随机人性化行为
     */
    private fun executeRandomHumanBehavior() {
        val behavior = antiDetectionManager.getRandomHumanBehavior()
        when (behavior) {
            "random_scroll" -> {
                Log.d(TAG, "执行随机行为: 随机滚动")
                Thread {
                    Thread.sleep(kotlin.random.Random.nextLong(1000, 3000))
                    if (kotlin.random.Random.nextBoolean()) scrollDown() else scrollUp()
                }.start()
            }
            "random_back" -> {
                Log.d(TAG, "执行随机行为: 随机返回")
                Thread {
                    Thread.sleep(kotlin.random.Random.nextLong(2000, 5000))
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }.start()
            }
            "pause_long" -> {
                Log.d(TAG, "执行随机行为: 长时间暂停")
                // 这个行为通过延迟实现，不需要额外操作
            }
            "fake_misclick" -> {
                Log.d(TAG, "执行随机行为: 模拟误点击")
                Thread {
                    Thread.sleep(kotlin.random.Random.nextLong(500, 2000))
                    val displayMetrics = resources.displayMetrics
                    val randomX = kotlin.random.Random.nextFloat() * displayMetrics.widthPixels
                    val randomY = kotlin.random.Random.nextFloat() * displayMetrics.heightPixels
                    click(randomX, randomY, useAntiDetection = false)
                }.start()
            }
        }
    }
    
    /**
     * 设置反检测配置
     */
    fun setAntiDetectionConfig(enabled: Boolean, level: AntiDetectionManager.HumanizationLevel, dailyLimit: Int = 50) {
        antiDetectionManager.setAntiDetectionConfig(enabled, level, dailyLimit)
    }
    
    /**
     * 获取反检测状态信息
     */
    fun getAntiDetectionStatus(): String {
        return antiDetectionManager.getStatusInfo()
    }
    
    /**
     * 调试功能：列出屏幕上所有可见的文本
     */
    fun debugListAllTexts(): List<String> {
        val rootNode = rootInActiveWindow ?: return emptyList()
        val allTexts = mutableListOf<String>()
        
        fun collectTexts(node: AccessibilityNodeInfo) {
            try {
                val nodeText = node.text?.toString()
                val contentDesc = node.contentDescription?.toString()
                val className = node.className?.toString() ?: ""
                
                if (!nodeText.isNullOrEmpty()) {
                    allTexts.add("Text: '$nodeText' (clickable=${node.isClickable}, class=$className)")
                }
                if (!contentDesc.isNullOrEmpty()) {
                    allTexts.add("Desc: '$contentDesc' (clickable=${node.isClickable}, class=$className)")
                }
                
                for (i in 0 until node.childCount) {
                    val childNode = node.getChild(i)
                    if (childNode != null) {
                        try {
                            collectTexts(childNode)
                        } finally {
                            childNode.recycle()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "收集文本时出错", e)
            }
        }
        
        collectTexts(rootNode)
        rootNode.recycle()
        
        Log.d(TAG, "屏幕上找到 ${allTexts.size} 个文本元素")
        allTexts.forEach { Log.d(TAG, it) }
        
        return allTexts
    }
    
    /**
     * 智能点击文本（多种策略）
     */
    fun smartClickByText(text: String): Boolean {
        Log.d(TAG, "智能点击文本: $text")
        
        // 策略1: 精确匹配
        if (clickByText(text, exactMatch = true, timeout = 1000)) {
            Log.d(TAG, "精确匹配成功")
            return true
        }
        
        // 策略2: 模糊匹配
        if (clickByText(text, exactMatch = false, timeout = 2000)) {
            Log.d(TAG, "模糊匹配成功")
            return true
        }
        
        // 策略3: 尝试部分匹配（如果文本太长）
        if (text.length > 5) {
            val shortText = text.substring(0, minOf(text.length, 10))
            if (clickByText(shortText, exactMatch = false, timeout = 1000)) {
                Log.d(TAG, "部分匹配成功: $shortText")
                return true
            }
        }
        
        // 策略4: 尝试去除空格和特殊字符
        val cleanText = text.replace(Regex("[\\s\\n\\r]+"), "").take(8)
        if (cleanText.isNotEmpty() && cleanText != text) {
            if (clickByText(cleanText, exactMatch = false, timeout = 1000)) {
                Log.d(TAG, "清理文本匹配成功: $cleanText")
                return true
            }
        }
        
        Log.w(TAG, "所有策略都失败了，尝试列出屏幕上的文本进行调试")
        debugListAllTexts()
        
        return false
    }
    
    /**
     * 设置轨迹显示
     */
    fun setTrajectoryDisplay(enabled: Boolean) {
        showTrajectory = enabled
        if (enabled) {
            trajectoryOverlay?.show()
            Log.d(TAG, "轨迹显示已启用")
        } else {
            trajectoryOverlay?.hide()
            Log.d(TAG, "轨迹显示已禁用")
        }
    }
    
    /**
     * 获取轨迹显示状态
     */
    fun isTrajectoryDisplayEnabled(): Boolean {
        return showTrajectory
    }
    
    /**
     * 检查服务是否可用
     */
    fun isServiceReady(): Boolean {
        return instance != null
    }
}

