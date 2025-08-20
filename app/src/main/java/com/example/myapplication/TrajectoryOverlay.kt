package com.example.myapplication

import android.content.Context
import android.graphics.*
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs

/**
 * 轨迹显示悬浮窗
 */
class TrajectoryOverlay(private val context: Context) {
    
    private var overlayView: TrajectoryView? = null
    private var windowManager: WindowManager? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isShowing = false
    
    companion object {
        private const val TRAJECTORY_DURATION = 3000L // 轨迹显示时长3秒
        private const val POINT_DURATION = 1000L // 点击点显示时长1秒
    }
    
    /**
     * 显示轨迹悬浮窗
     */
    fun show() {
        if (isShowing) return
        
        try {
            windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            overlayView = TrajectoryView(context)
            
            layoutParams = WindowManager.LayoutParams().apply {
                type = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                }
                flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or 
                       WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                       WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                format = PixelFormat.TRANSLUCENT
                width = WindowManager.LayoutParams.MATCH_PARENT
                height = WindowManager.LayoutParams.MATCH_PARENT
                gravity = android.view.Gravity.TOP or android.view.Gravity.START
            }
            
            windowManager?.addView(overlayView, layoutParams)
            isShowing = true
            
        } catch (e: Exception) {
            android.util.Log.e("TrajectoryOverlay", "显示轨迹悬浮窗失败", e)
        }
    }
    
    /**
     * 隐藏轨迹悬浮窗
     */
    fun hide() {
        if (!isShowing) return
        
        try {
            overlayView?.let { view ->
                windowManager?.removeView(view)
            }
            isShowing = false
            overlayView = null
            windowManager = null
        } catch (e: Exception) {
            android.util.Log.e("TrajectoryOverlay", "隐藏轨迹悬浮窗失败", e)
        }
    }
    
    /**
     * 显示点击轨迹
     */
    fun showClickTrajectory(x: Float, y: Float) {
        overlayView?.addClickPoint(x, y)
    }
    
    /**
     * 显示滑动轨迹
     */
    fun showSwipeTrajectory(path: List<Pair<Float, Float>>) {
        overlayView?.addSwipePath(path)
    }
    
    /**
     * 自定义轨迹显示View
     */
    private class TrajectoryView(context: Context) : View(context) {
        
        private val clickPoints = CopyOnWriteArrayList<ClickPoint>()
        private val swipePaths = CopyOnWriteArrayList<SwipePath>()
        
        // 画笔配置
        private val clickPaint = Paint().apply {
            color = Color.RED
            alpha = 200
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        
        private val clickRingPaint = Paint().apply {
            color = Color.RED
            alpha = 150
            style = Paint.Style.STROKE
            strokeWidth = 4f
            isAntiAlias = true
        }
        
        private val swipePaint = Paint().apply {
            color = Color.BLUE
            alpha = 180
            style = Paint.Style.STROKE
            strokeWidth = 8f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
        
        private val arrowPaint = Paint().apply {
            color = Color.BLUE
            alpha = 200
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        
        /**
         * 添加点击点
         */
        fun addClickPoint(x: Float, y: Float) {
            val clickPoint = ClickPoint(x, y, System.currentTimeMillis())
            clickPoints.add(clickPoint)
            invalidate()
            
            // 延迟移除点击点
            postDelayed({
                clickPoints.remove(clickPoint)
                invalidate()
            }, POINT_DURATION)
        }
        
        /**
         * 添加滑动路径
         */
        fun addSwipePath(path: List<Pair<Float, Float>>) {
            if (path.size < 2) return
            
            val swipePath = SwipePath(path, System.currentTimeMillis())
            swipePaths.add(swipePath)
            invalidate()
            
            // 延迟移除滑动路径
            postDelayed({
                swipePaths.remove(swipePath)
                invalidate()
            }, TRAJECTORY_DURATION)
        }
        
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            
            val currentTime = System.currentTimeMillis()
            
            // 绘制滑动轨迹
            for (swipePath in swipePaths) {
                drawSwipePath(canvas, swipePath, currentTime)
            }
            
            // 绘制点击点
            for (clickPoint in clickPoints) {
                drawClickPoint(canvas, clickPoint, currentTime)
            }
        }
        
        /**
         * 绘制点击点
         */
        private fun drawClickPoint(canvas: Canvas, clickPoint: ClickPoint, currentTime: Long) {
            val elapsed = currentTime - clickPoint.timestamp
            val alpha = ((POINT_DURATION - elapsed).toFloat() / POINT_DURATION * 255).toInt().coerceIn(0, 255)
            
            // 主点
            clickPaint.alpha = alpha
            canvas.drawCircle(clickPoint.x, clickPoint.y, 20f, clickPaint)
            
            // 扩散圆环
            val ringRadius = 20f + (elapsed.toFloat() / POINT_DURATION * 40f)
            clickRingPaint.alpha = (alpha * 0.6f).toInt()
            canvas.drawCircle(clickPoint.x, clickPoint.y, ringRadius, clickRingPaint)
        }
        
        /**
         * 绘制滑动路径
         */
        private fun drawSwipePath(canvas: Canvas, swipePath: SwipePath, currentTime: Long) {
            val elapsed = currentTime - swipePath.timestamp
            val alpha = ((TRAJECTORY_DURATION - elapsed).toFloat() / TRAJECTORY_DURATION * 255).toInt().coerceIn(0, 255)
            
            swipePaint.alpha = alpha
            arrowPaint.alpha = alpha
            
            val path = Path()
            val points = swipePath.points
            
            if (points.isNotEmpty()) {
                path.moveTo(points[0].first, points[0].second)
                
                // 绘制路径
                for (i in 1 until points.size) {
                    path.lineTo(points[i].first, points[i].second)
                }
                
                canvas.drawPath(path, swipePaint)
                
                // 绘制起点
                canvas.drawCircle(points[0].first, points[0].second, 15f, arrowPaint)
                
                // 绘制箭头指向终点
                if (points.size >= 2) {
                    val lastIndex = points.size - 1
                    val secondLastIndex = points.size - 2
                    
                    val endX = points[lastIndex].first
                    val endY = points[lastIndex].second
                    val startX = points[secondLastIndex].first
                    val startY = points[secondLastIndex].second
                    
                    drawArrow(canvas, startX, startY, endX, endY)
                }
            }
        }
        
        /**
         * 绘制箭头
         */
        private fun drawArrow(canvas: Canvas, startX: Float, startY: Float, endX: Float, endY: Float) {
            val arrowLength = 30f
            val arrowAngle = Math.PI / 6
            
            val angle = Math.atan2((endY - startY).toDouble(), (endX - startX).toDouble())
            
            val arrowX1 = (endX - arrowLength * Math.cos(angle - arrowAngle)).toFloat()
            val arrowY1 = (endY - arrowLength * Math.sin(angle - arrowAngle)).toFloat()
            
            val arrowX2 = (endX - arrowLength * Math.cos(angle + arrowAngle)).toFloat()
            val arrowY2 = (endY - arrowLength * Math.sin(angle + arrowAngle)).toFloat()
            
            val arrowPath = Path().apply {
                moveTo(endX, endY)
                lineTo(arrowX1, arrowY1)
                lineTo(arrowX2, arrowY2)
                close()
            }
            
            canvas.drawPath(arrowPath, arrowPaint)
        }
        
        /**
         * 点击点数据类
         */
        private data class ClickPoint(
            val x: Float,
            val y: Float,
            val timestamp: Long
        )
        
        /**
         * 滑动路径数据类
         */
        private data class SwipePath(
            val points: List<Pair<Float, Float>>,
            val timestamp: Long
        )
    }
}
