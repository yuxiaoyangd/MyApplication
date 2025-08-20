package com.example.myapplication

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.*
import java.text.SimpleDateFormat
import java.util.*

class TaskConfigActivity : Activity() {

    private lateinit var editTaskName: EditText
    private lateinit var editExecuteTime: EditText
    private lateinit var checkBoxRepeating: CheckBox
    private lateinit var commandContainer: LinearLayout
    private lateinit var btnAddCommand: Button
    private lateinit var btnSaveTask: Button
    private lateinit var btnTestTask: Button
    private lateinit var btnWechatTemplate: Button
    private lateinit var btnCustomTemplate: Button

    private val commands = mutableListOf<TaskCommand>()
    private val taskManager = TaskManager.getInstance()
    private var editingTaskId: String? = null
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task_config)

        initViews()
        setupClickListeners()
        
        // 检查是否是编辑模式
        editingTaskId = intent.getStringExtra("task_id")
        if (editingTaskId != null) {
            isEditMode = true
            loadTaskForEditing(editingTaskId!!)
        }
    }

    private fun initViews() {
        editTaskName = findViewById(R.id.editTaskName)
        editExecuteTime = findViewById(R.id.editExecuteTime)
        checkBoxRepeating = findViewById(R.id.checkBoxRepeating)
        commandContainer = findViewById(R.id.commandContainer)
        btnAddCommand = findViewById(R.id.btnAddCommand)
        btnSaveTask = findViewById(R.id.btnSaveTask)
        btnTestTask = findViewById(R.id.btnTestTask)
        btnWechatTemplate = findViewById(R.id.btnWechatTemplate)
        btnCustomTemplate = findViewById(R.id.btnCustomTemplate)
    }

    private fun setupClickListeners() {
        btnAddCommand.setOnClickListener {
            showCommandDialog()
        }

        btnSaveTask.setOnClickListener {
            saveTask()
        }

        btnTestTask.setOnClickListener {
            testTask()
        }

        btnWechatTemplate.setOnClickListener {
            loadWechatTemplate()
        }

        btnCustomTemplate.setOnClickListener {
            loadCustomTemplate()
        }
    }

    private fun showCommandDialog() {
        val commandTypes = arrayOf(
            "点击坐标", "点击文本", "滑动手势", "打开应用", 
            "等待", "向下滚动", "向上滚动", "输入文本", "返回键", "Home键"
        )

        val builder = android.app.AlertDialog.Builder(this)
        builder.setTitle("选择操作类型")
        builder.setItems(commandTypes) { _, which ->
            when (which) {
                0 -> showClickCoordinateDialog()
                1 -> showClickTextDialog()
                2 -> showSwipeDialog()
                3 -> showOpenAppDialog()
                4 -> showWaitDialog()
                5 -> addCommand(CommandType.SCROLL_DOWN, emptyMap())
                6 -> addCommand(CommandType.SCROLL_UP, emptyMap())
                7 -> showInputTextDialog()
                8 -> addCommand(CommandType.BACK, emptyMap())
                9 -> addCommand(CommandType.HOME, emptyMap())
            }
        }
        builder.show()
    }

    private fun showClickCoordinateDialog() {
        val dialogView = layoutInflater.inflate(android.R.layout.select_dialog_item, null)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
        }

        val xEdit = EditText(this).apply {
            hint = "X坐标"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val yEdit = EditText(this).apply {
            hint = "Y坐标"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val delayEdit = EditText(this).apply {
            hint = "延迟时间(毫秒，可选)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        layout.addView(TextView(this).apply { text = "点击坐标设置" })
        layout.addView(xEdit)
        layout.addView(yEdit)
        layout.addView(delayEdit)

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("点击坐标")
            .setView(layout)
            .setPositiveButton("确定") { _, _ ->
                val x = xEdit.text.toString()
                val y = yEdit.text.toString()
                val delay = delayEdit.text.toString().toLongOrNull() ?: 0L

                if (x.isNotEmpty() && y.isNotEmpty()) {
                    val params = mapOf("x" to x, "y" to y)
                    addCommand(CommandType.CLICK, params, delay)
                }
            }
            .setNegativeButton("取消", null)
            .create()

        dialog.show()
    }

    private fun showClickTextDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
        }

        val textEdit = EditText(this).apply {
            hint = "要点击的文本内容"
        }
        val delayEdit = EditText(this).apply {
            hint = "延迟时间(毫秒，可选)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        layout.addView(TextView(this).apply { text = "点击文本设置" })
        layout.addView(textEdit)
        layout.addView(delayEdit)

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("点击文本")
            .setView(layout)
            .setPositiveButton("确定") { _, _ ->
                val text = textEdit.text.toString()
                val delay = delayEdit.text.toString().toLongOrNull() ?: 0L

                if (text.isNotEmpty()) {
                    val params = mapOf("text" to text)
                    addCommand(CommandType.CLICK_TEXT, params, delay)
                }
            }
            .setNegativeButton("取消", null)
            .create()

        dialog.show()
    }

    private fun showSwipeDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
        }

        val startXEdit = EditText(this).apply { hint = "起始X坐标"; inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        val startYEdit = EditText(this).apply { hint = "起始Y坐标"; inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        val endXEdit = EditText(this).apply { hint = "结束X坐标"; inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        val endYEdit = EditText(this).apply { hint = "结束Y坐标"; inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        val durationEdit = EditText(this).apply { hint = "滑动时长(毫秒)"; inputType = android.text.InputType.TYPE_CLASS_NUMBER }

        layout.addView(TextView(this).apply { text = "滑动手势设置" })
        layout.addView(startXEdit)
        layout.addView(startYEdit)
        layout.addView(endXEdit)
        layout.addView(endYEdit)
        layout.addView(durationEdit)

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("滑动手势")
            .setView(layout)
            .setPositiveButton("确定") { _, _ ->
                val startX = startXEdit.text.toString()
                val startY = startYEdit.text.toString()
                val endX = endXEdit.text.toString()
                val endY = endYEdit.text.toString()
                val duration = durationEdit.text.toString().ifEmpty { "500" }

                if (startX.isNotEmpty() && startY.isNotEmpty() && endX.isNotEmpty() && endY.isNotEmpty()) {
                    val params = mapOf(
                        "startX" to startX, "startY" to startY,
                        "endX" to endX, "endY" to endY, "duration" to duration
                    )
                    addCommand(CommandType.SWIPE, params)
                }
            }
            .setNegativeButton("取消", null)
            .create()

        dialog.show()
    }

    private fun showOpenAppDialog() {
        val commonApps = arrayOf(
            "微信 (com.tencent.mm)",
            "支付宝 (com.eg.android.AlipayGphone)", 
            "京东 (com.jingdong.app.mall)",
            "淘宝 (com.taobao.taobao)",
            "抖音 (com.ss.android.ugc.aweme)",
            "QQ (com.tencent.mobileqq)",
            "美团 (com.sankuai.meituan)",
            "自定义输入..."
        )

        val builder = android.app.AlertDialog.Builder(this)
        builder.setTitle("选择要打开的应用")
        builder.setItems(commonApps) { _, which ->
            when (which) {
                0 -> addCommand(CommandType.OPEN_APP, mapOf("package" to "com.tencent.mm"))
                1 -> addCommand(CommandType.OPEN_APP, mapOf("package" to "com.eg.android.AlipayGphone"))
                2 -> addCommand(CommandType.OPEN_APP, mapOf("package" to "com.jingdong.app.mall"))
                3 -> addCommand(CommandType.OPEN_APP, mapOf("package" to "com.taobao.taobao"))
                4 -> addCommand(CommandType.OPEN_APP, mapOf("package" to "com.ss.android.ugc.aweme"))
                5 -> addCommand(CommandType.OPEN_APP, mapOf("package" to "com.tencent.mobileqq"))
                6 -> addCommand(CommandType.OPEN_APP, mapOf("package" to "com.sankuai.meituan"))
                7 -> showCustomAppDialog() // 自定义输入
            }
        }
        builder.show()
    }
    
    private fun showCustomAppDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
        }

        val appEdit = EditText(this).apply {
            hint = "应用包名 (例如：com.example.app)"
        }

        layout.addView(TextView(this).apply { text = "自定义应用包名" })
        layout.addView(appEdit)

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("自定义应用")
            .setView(layout)
            .setPositiveButton("确定") { _, _ ->
                val packageName = appEdit.text.toString()
                if (packageName.isNotEmpty()) {
                    val params = mapOf("package" to packageName)
                    addCommand(CommandType.OPEN_APP, params)
                }
            }
            .setNegativeButton("取消", null)
            .create()

        dialog.show()
    }

    private fun showWaitDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
        }

        val timeEdit = EditText(this).apply {
            hint = "等待时间(毫秒)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        layout.addView(TextView(this).apply { text = "等待时间设置" })
        layout.addView(timeEdit)

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("等待")
            .setView(layout)
            .setPositiveButton("确定") { _, _ ->
                val time = timeEdit.text.toString()
                if (time.isNotEmpty()) {
                    val params = mapOf("time" to time)
                    addCommand(CommandType.WAIT, params)
                }
            }
            .setNegativeButton("取消", null)
            .create()

        dialog.show()
    }

    private fun showInputTextDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
        }

        val textEdit = EditText(this).apply {
            hint = "要输入的文本"
        }

        layout.addView(TextView(this).apply { text = "输入文本设置" })
        layout.addView(textEdit)

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("输入文本")
            .setView(layout)
            .setPositiveButton("确定") { _, _ ->
                val text = textEdit.text.toString()
                if (text.isNotEmpty()) {
                    val params = mapOf("text" to text)
                    addCommand(CommandType.INPUT_TEXT, params)
                }
            }
            .setNegativeButton("取消", null)
            .create()

        dialog.show()
    }

    private fun addCommand(type: CommandType, params: Map<String, String>, delay: Long = 0) {
        val command = TaskCommand(type, params, delay)
        commands.add(command)
        updateCommandList()
    }

    private fun updateCommandList() {
        commandContainer.removeAllViews()
        
        commands.forEachIndexed { index, command ->
            val commandView = createCommandView(command, index)
            commandContainer.addView(commandView)
        }
    }

    private fun createCommandView(command: TaskCommand, index: Int): View {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(16, 8, 16, 8)
            setBackgroundResource(android.R.drawable.editbox_background)
        }

        val textView = TextView(this).apply {
            text = formatCommandText(command)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            textSize = 14f
        }

        val deleteButton = Button(this).apply {
            text = "删除"
            textSize = 12f
            setOnClickListener {
                commands.removeAt(index)
                updateCommandList()
            }
        }

        layout.addView(textView)
        layout.addView(deleteButton)

        return layout
    }

    private fun formatCommandText(command: TaskCommand): String {
        val delayText = if (command.delay > 0) " (延迟${command.delay}ms)" else ""
        
        return when (command.type) {
            CommandType.CLICK -> "点击坐标 (${command.params["x"]}, ${command.params["y"]})$delayText"
            CommandType.CLICK_TEXT -> "点击文本: ${command.params["text"]}$delayText"
            CommandType.SWIPE -> "滑动: (${command.params["startX"]},${command.params["startY"]}) -> (${command.params["endX"]},${command.params["endY"]})"
            CommandType.OPEN_APP -> "打开应用: ${command.params["package"]}"
            CommandType.WAIT -> "等待 ${command.params["time"]}ms"
            CommandType.SCROLL_DOWN -> "向下滚动"
            CommandType.SCROLL_UP -> "向上滚动"
            CommandType.INPUT_TEXT -> "输入文本: ${command.params["text"]}"
            CommandType.BACK -> "返回键"
            CommandType.HOME -> "Home键"
        }
    }

    private fun loadTaskForEditing(taskId: String) {
        val task = taskManager.getTaskById(taskId)
        if (task != null) {
            editTaskName.setText(task.name)
            editExecuteTime.setText(task.executeTime)
            checkBoxRepeating.isChecked = task.isRepeating
            
            commands.clear()
            commands.addAll(task.commands)
            updateCommandList()
            
            // 更新按钮文本
            btnSaveTask.text = "更新任务"
            title = "编辑任务"
        }
    }
    
    private fun loadWechatTemplate() {
        commands.clear()
        
        // 微信模板：打开微信 -> 等待 -> 向下滚动 -> 点击小程序 -> 点击按钮
        addCommand(CommandType.OPEN_APP, mapOf("package" to "com.tencent.mm"))
        addCommand(CommandType.WAIT, mapOf("time" to "3000"))
        addCommand(CommandType.SCROLL_DOWN, emptyMap())
        addCommand(CommandType.WAIT, mapOf("time" to "1000"))
        addCommand(CommandType.CLICK_TEXT, mapOf("text" to "小程序"))
        addCommand(CommandType.WAIT, mapOf("time" to "2000"))
        addCommand(CommandType.CLICK_TEXT, mapOf("text" to "2元"))
        
        Toast.makeText(this, "已加载微信模板", Toast.LENGTH_SHORT).show()
        updateCommandList()
    }

    private fun loadCustomTemplate() {
        // 用户可以自定义其他模板
        Toast.makeText(this, "自定义模板功能待开发", Toast.LENGTH_SHORT).show()
    }

    private fun saveTask() {
        val name = editTaskName.text.toString().trim()
        val time = editExecuteTime.text.toString().trim()
        
        if (name.isEmpty()) {
            Toast.makeText(this, "请输入任务名称", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (time.isEmpty()) {
            Toast.makeText(this, "请输入执行时间", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (commands.isEmpty()) {
            Toast.makeText(this, "请添加至少一个操作命令", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (isEditMode && editingTaskId != null) {
            // 编辑模式：更新现有任务
            val updatedTask = ScheduledTask(
                id = editingTaskId!!,
                name = name,
                executeTime = time,
                commands = commands.toList(),
                isRepeating = checkBoxRepeating.isChecked
            )
            taskManager.updateTask(updatedTask)
            Toast.makeText(this, "任务更新成功", Toast.LENGTH_SHORT).show()
        } else {
            // 新建模式：创建新任务
            val task = ScheduledTask(
                name = name,
                executeTime = time,
                commands = commands.toList(),
                isRepeating = checkBoxRepeating.isChecked
            )
            taskManager.addTask(task)
            Toast.makeText(this, "任务保存成功", Toast.LENGTH_SHORT).show()
        }
        
        finish()
    }

    private fun testTask() {
        if (commands.isEmpty()) {
            Toast.makeText(this, "请先添加操作命令", Toast.LENGTH_SHORT).show()
            return
        }
        
        val accessibilityService = MyAccessibilityService.getInstance()
        if (accessibilityService == null) {
            Toast.makeText(this, "请先开启无障碍服务", Toast.LENGTH_LONG).show()
            return
        }
        
        Toast.makeText(this, "开始测试执行任务...", Toast.LENGTH_SHORT).show()
        
        // 创建临时任务进行测试
        val testTask = ScheduledTask(
            name = "测试任务",
            executeTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
            commands = commands.toList(),
            isRepeating = false
        )
        
        // 手动执行任务（不通过定时器）
        Thread {
            try {
                commands.forEach { command ->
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
                            accessibilityService.clickByText(text)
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
                            accessibilityService.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                        }
                        CommandType.HOME -> {
                            accessibilityService.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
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
                    
                    Thread.sleep(500) // 命令间隔
                }
                
                runOnUiThread {
                    Toast.makeText(this@TaskConfigActivity, "测试执行完成", Toast.LENGTH_SHORT).show()
                }
                
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@TaskConfigActivity, "测试执行失败: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }
}
