package com.example.myapplication

import android.util.Log
import kotlin.random.Random

/**
 * 反检测管理器
 * 提供各种反检测功能，避免被应用识别为自动化操作
 */
class AntiDetectionManager private constructor() {
    
    companion object {
        private const val TAG = "AntiDetectionManager"
        
        @Volatile
        private var INSTANCE: AntiDetectionManager? = null
        
        fun getInstance(): AntiDetectionManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AntiDetectionManager().also { INSTANCE = it }
            }
        }
    }
    
    // 配置参数
    private var isAntiDetectionEnabled = true
    private var humanizationLevel = HumanizationLevel.MEDIUM
    private var lastOperationTime = 0L
    private var operationCount = 0
    private var dailyOperationLimit = 50 // 每日操作次数限制
    
    /**
     * 人性化程度枚举
     */
    enum class HumanizationLevel {
        LOW,    // 基础随机化
        MEDIUM, // 中等人性化
        HIGH    // 高度人性化
    }
    
    /**
     * 获取随机化的延迟时间
     * @param baseDelay 基础延迟时间（毫秒）
     * @return 随机化后的延迟时间
     */
    fun getRandomizedDelay(baseDelay: Long): Long {
        if (!isAntiDetectionEnabled) return baseDelay
        
        return when (humanizationLevel) {
            HumanizationLevel.LOW -> {
                // 基础随机化：±20%
                val variance = (baseDelay * 0.2).toLong()
                baseDelay + Random.nextLong(-variance, variance)
            }
            HumanizationLevel.MEDIUM -> {
                // 中等随机化：±40%，偶尔有长停顿
                val variance = (baseDelay * 0.4).toLong()
                val randomDelay = baseDelay + Random.nextLong(-variance, variance)
                
                // 5% 概率有长停顿（模拟人思考或被打断）
                if (Random.nextFloat() < 0.05f) {
                    randomDelay + Random.nextLong(2000, 8000)
                } else {
                    randomDelay
                }
            }
            HumanizationLevel.HIGH -> {
                // 高度随机化：±60%，更多人性化停顿
                val variance = (baseDelay * 0.6).toLong()
                val randomDelay = baseDelay + Random.nextLong(-variance, variance)
                
                // 10% 概率有长停顿，3% 概率有超长停顿
                when {
                    Random.nextFloat() < 0.03f -> randomDelay + Random.nextLong(10000, 30000) // 超长停顿
                    Random.nextFloat() < 0.10f -> randomDelay + Random.nextLong(3000, 10000)  // 长停顿
                    else -> randomDelay
                }
            }
        }.coerceAtLeast(100) // 最小延迟100ms
    }
    
    /**
     * 获取随机化的点击坐标
     * @param originalX 原始X坐标
     * @param originalY 原始Y坐标
     * @param radius 随机偏移半径（像素）
     * @return 随机化后的坐标对
     */
    fun getRandomizedCoordinates(originalX: Float, originalY: Float, radius: Int = 15): Pair<Float, Float> {
        if (!isAntiDetectionEnabled) return Pair(originalX, originalY)
        
        val angle = Random.nextFloat() * 2 * Math.PI
        val distance = Random.nextFloat() * radius
        
        val offsetX = (distance * Math.cos(angle)).toFloat()
        val offsetY = (distance * Math.sin(angle)).toFloat()
        
        return Pair(originalX + offsetX, originalY + offsetY)
    }
    
    /**
     * 生成随机化的滑动路径
     * @param startX 起始X坐标
     * @param startY 起始Y坐标  
     * @param endX 结束X坐标
     * @param endY 结束Y坐标
     * @return 包含中间点的路径坐标列表
     */
    fun generateHumanizedSwipePath(startX: Float, startY: Float, endX: Float, endY: Float): List<Pair<Float, Float>> {
        if (!isAntiDetectionEnabled) {
            return listOf(Pair(startX, startY), Pair(endX, endY))
        }
        
        val path = mutableListOf<Pair<Float, Float>>()
        path.add(Pair(startX, startY))
        
        // 根据人性化程度添加中间点
        val segmentCount = when (humanizationLevel) {
            HumanizationLevel.LOW -> 2
            HumanizationLevel.MEDIUM -> Random.nextInt(3, 6)
            HumanizationLevel.HIGH -> Random.nextInt(5, 10)
        }
        
        for (i in 1 until segmentCount) {
            val progress = i.toFloat() / segmentCount
            val baseX = startX + (endX - startX) * progress
            val baseY = startY + (endY - startY) * progress
            
            // 添加随机偏移，模拟手指轨迹的不规则性
            val maxOffset = when (humanizationLevel) {
                HumanizationLevel.LOW -> 5f
                HumanizationLevel.MEDIUM -> 15f
                HumanizationLevel.HIGH -> 25f
            }
            
            val offsetX = Random.nextFloat() * maxOffset * 2 - maxOffset
            val offsetY = Random.nextFloat() * maxOffset * 2 - maxOffset
            
            path.add(Pair(baseX + offsetX, baseY + offsetY))
        }
        
        path.add(Pair(endX, endY))
        return path
    }
    
    /**
     * 获取随机化的滑动持续时间
     * @param baseDuration 基础持续时间
     * @return 随机化后的持续时间
     */
    fun getRandomizedSwipeDuration(baseDuration: Long): Long {
        if (!isAntiDetectionEnabled) return baseDuration
        
        return when (humanizationLevel) {
            HumanizationLevel.LOW -> {
                baseDuration + Random.nextLong(-100, 200)
            }
            HumanizationLevel.MEDIUM -> {
                baseDuration + Random.nextLong(-300, 500)
            }
            HumanizationLevel.HIGH -> {
                // 模拟不同的滑动速度
                val speedVariation = Random.nextFloat()
                when {
                    speedVariation < 0.1f -> baseDuration + Random.nextLong(800, 1500) // 慢速滑动
                    speedVariation < 0.8f -> baseDuration + Random.nextLong(-200, 400) // 正常速度
                    else -> baseDuration + Random.nextLong(-400, -100) // 快速滑动
                }
            }
        }.coerceAtLeast(200) // 最小持续时间200ms
    }
    
    /**
     * 检查是否应该执行操作（频率限制）
     * @return true如果可以执行，false如果应该跳过
     */
    fun shouldExecuteOperation(): Boolean {
        val currentTime = System.currentTimeMillis()
        
        // 检查操作间隔（避免操作过于频繁）
        val minInterval = when (humanizationLevel) {
            HumanizationLevel.LOW -> 500L
            HumanizationLevel.MEDIUM -> 1000L  
            HumanizationLevel.HIGH -> 2000L
        }
        
        if (currentTime - lastOperationTime < minInterval) {
            Log.d(TAG, "操作过于频繁，跳过此次操作")
            return false
        }
        
        // 检查每日操作次数限制
        if (operationCount >= dailyOperationLimit) {
            Log.d(TAG, "已达到每日操作次数限制")
            return false
        }
        
        lastOperationTime = currentTime
        operationCount++
        return true
    }
    
    /**
     * 模拟人性化的随机行为
     * @return 随机行为描述，null表示不执行随机行为
     */
    fun getRandomHumanBehavior(): String? {
        if (!isAntiDetectionEnabled) return null
        
        val behaviorChance = when (humanizationLevel) {
            HumanizationLevel.LOW -> 0.02f    // 2% 概率
            HumanizationLevel.MEDIUM -> 0.05f // 5% 概率  
            HumanizationLevel.HIGH -> 0.10f   // 10% 概率
        }
        
        if (Random.nextFloat() < behaviorChance) {
            val behaviors = listOf(
                "random_scroll", // 随机滚动
                "random_back",   // 随机返回
                "pause_long",    // 长时间暂停
                "fake_misclick"  // 模拟误点击
            )
            return behaviors.random()
        }
        
        return null
    }
    
    /**
     * 检查是否需要冷却（避免在敏感时间段操作）
     * @return true如果需要冷却，false如果可以继续
     */
    fun needsCooldown(): Boolean {
        val calendar = java.util.Calendar.getInstance()
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        
        // 避免在深夜时间段执行（看起来不像人类行为）
        if (hour in 1..5) {
            Log.d(TAG, "深夜时间段，建议避免自动化操作")
            return true
        }
        
        // 模拟工作日和周末的不同行为模式
        val dayOfWeek = calendar.get(java.util.Calendar.DAY_OF_WEEK)
        val isWeekend = dayOfWeek == java.util.Calendar.SATURDAY || dayOfWeek == java.util.Calendar.SUNDAY
        
        if (!isWeekend && hour in 9..17) {
            // 工作时间，降低操作频率
            if (Random.nextFloat() < 0.3f) {
                Log.d(TAG, "工作时间，随机跳过操作")
                return true
            }
        }
        
        return false
    }
    
    /**
     * 设置反检测配置
     */
    fun setAntiDetectionConfig(enabled: Boolean, level: HumanizationLevel, dailyLimit: Int = 50) {
        isAntiDetectionEnabled = enabled
        humanizationLevel = level
        dailyOperationLimit = dailyLimit
        Log.d(TAG, "反检测配置已更新: enabled=$enabled, level=$level, dailyLimit=$dailyLimit")
    }
    
    /**
     * 重置每日统计
     */
    fun resetDailyStats() {
        operationCount = 0
        Log.d(TAG, "每日统计已重置")
    }
    
    /**
     * 获取当前状态信息
     */
    fun getStatusInfo(): String {
        return """
            反检测状态: ${if (isAntiDetectionEnabled) "启用" else "禁用"}
            人性化程度: $humanizationLevel
            今日操作次数: $operationCount/$dailyOperationLimit
            上次操作时间: ${if (lastOperationTime > 0) java.util.Date(lastOperationTime) else "无"}
        """.trimIndent()
    }
}
