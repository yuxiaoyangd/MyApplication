package com.example.myapplication

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.*

class TaskListActivity : Activity() {

    private lateinit var listViewTasks: ListView
    private lateinit var buttonAddTask: Button
    private lateinit var textViewNoTasks: TextView
    
    private val taskManager = TaskManager.getInstance()
    private lateinit var adapter: TaskListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task_list)

        initViews()
        setupClickListeners()
        loadTasks()
    }

    override fun onResume() {
        super.onResume()
        loadTasks() // 每次回到页面时刷新任务列表
    }

    private fun initViews() {
        listViewTasks = findViewById(R.id.listViewTasks)
        buttonAddTask = findViewById(R.id.buttonAddTask)
        textViewNoTasks = findViewById(R.id.textViewNoTasks)
    }

    private fun setupClickListeners() {
        buttonAddTask.setOnClickListener {
            val intent = Intent(this, TaskConfigActivity::class.java)
            startActivity(intent)
        }
    }

    private fun loadTasks() {
        val tasks = taskManager.getAllTasks()
        
        if (tasks.isEmpty()) {
            listViewTasks.visibility = android.view.View.GONE
            textViewNoTasks.visibility = android.view.View.VISIBLE
        } else {
            listViewTasks.visibility = android.view.View.VISIBLE
            textViewNoTasks.visibility = android.view.View.GONE
            
            adapter = TaskListAdapter(this, tasks) { taskId, action ->
                when (action) {
                    "toggle" -> {
                        val task = tasks.find { it.id == taskId }
                        task?.let {
                            taskManager.toggleTask(taskId, !it.isEnabled)
                            loadTasks() // 刷新列表
                        }
                    }
                    "delete" -> {
                        showDeleteConfirmDialog(taskId)
                    }
                    "edit" -> {
                        val intent = Intent(this, TaskConfigActivity::class.java)
                        intent.putExtra("task_id", taskId)
                        startActivity(intent)
                    }
                }
            }
            
            listViewTasks.adapter = adapter
        }
    }

    private fun showDeleteConfirmDialog(taskId: String) {
        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("确认删除")
            .setMessage("确定要删除这个定时任务吗？")
            .setPositiveButton("删除") { _, _ ->
                taskManager.removeTask(taskId)
                loadTasks()
                Toast.makeText(this, "任务已删除", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .create()

        dialog.show()
    }
}

/**
 * 任务列表适配器
 */
class TaskListAdapter(
    private val context: Activity,
    private val tasks: List<ScheduledTask>,
    private val onAction: (String, String) -> Unit
) : BaseAdapter() {

    override fun getCount(): Int = tasks.size

    override fun getItem(position: Int): ScheduledTask = tasks[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup?): android.view.View {
        val view = convertView ?: context.layoutInflater.inflate(
            android.R.layout.simple_list_item_2, parent, false
        )

        val task = getItem(position)
        
        val titleView = view.findViewById<TextView>(android.R.id.text1)
        val subtitleView = view.findViewById<TextView>(android.R.id.text2)

        titleView.text = "${task.name} - ${task.executeTime}"
        subtitleView.text = "${if (task.isEnabled) "✓ 已启用" else "✗ 已禁用"} | ${if (task.isRepeating) "每天重复" else "单次执行"} | ${task.commands.size}个操作"

        // 根据任务状态设置颜色
        titleView.setTextColor(if (task.isEnabled) 0xFF4CAF50.toInt() else 0xFF9E9E9E.toInt())

        view.setOnClickListener {
            showTaskActionDialog(task)
        }

        return view
    }

    private fun showTaskActionDialog(task: ScheduledTask) {
        val actions = arrayOf("启用/禁用", "删除任务", "编辑任务")
        
        val dialog = android.app.AlertDialog.Builder(context)
            .setTitle(task.name)
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> onAction(task.id, "toggle")
                    1 -> onAction(task.id, "delete")
                    2 -> onAction(task.id, "edit")
                }
            }
            .create()

        dialog.show()
    }
}
