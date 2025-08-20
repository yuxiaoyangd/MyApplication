package com.example.myapplication

/**
 * 定时任务示例
 * 这个文件包含了一些常用的任务配置示例
 */
object TaskExamples {

    /**
     * 创建微信签到任务示例
     * 时间：每天23:05执行
     * 操作：打开微信 -> 等待加载 -> 向下滚动 -> 点击小程序 -> 点击签到按钮
     */
    fun createWechatCheckInTask(): ScheduledTask {
        val commands = listOf(
            TaskCommand(CommandType.OPEN_APP, mapOf("package" to "com.tencent.mm")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "3000")), // 等待3秒
            TaskCommand(CommandType.SCROLL_DOWN, emptyMap()),
            TaskCommand(CommandType.WAIT, mapOf("time" to "1000")),
            TaskCommand(CommandType.CLICK_TEXT, mapOf("text" to "小程序")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "2000")),
            TaskCommand(CommandType.CLICK_TEXT, mapOf("text" to "签到")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "1000")),
            TaskCommand(CommandType.CLICK_TEXT, mapOf("text" to "2元"))
        )

        return ScheduledTask(
            name = "微信签到任务",
            executeTime = "23:05",
            commands = commands,
            isRepeating = true
        )
    }

    /**
     * 创建支付宝蚂蚁森林收能量任务
     * 时间：每天07:30执行
     */
    fun createAntForestTask(): ScheduledTask {
        val commands = listOf(
            TaskCommand(CommandType.OPEN_APP, mapOf("package" to "com.eg.android.AlipayGphone")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "3000")),
            TaskCommand(CommandType.CLICK_TEXT, mapOf("text" to "蚂蚁森林")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "5000")),
            // 收取能量球（可能需要多次点击）
            TaskCommand(CommandType.CLICK, mapOf("x" to "300", "y" to "400")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "500")),
            TaskCommand(CommandType.CLICK, mapOf("x" to "500", "y" to "350")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "500")),
            TaskCommand(CommandType.CLICK, mapOf("x" to "700", "y" to "450")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "1000")),
            // 收取好友能量
            TaskCommand(CommandType.CLICK_TEXT, mapOf("text" to "看看朋友")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "2000"))
        )

        return ScheduledTask(
            name = "蚂蚁森林收能量",
            executeTime = "07:30",
            commands = commands,
            isRepeating = true
        )
    }

    /**
     * 创建京东签到任务
     */
    fun createJDCheckInTask(): ScheduledTask {
        val commands = listOf(
            TaskCommand(CommandType.OPEN_APP, mapOf("package" to "com.jingdong.app.mall")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "4000")),
            TaskCommand(CommandType.CLICK_TEXT, mapOf("text" to "签到")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "2000")),
            TaskCommand(CommandType.CLICK_TEXT, mapOf("text" to "立即签到")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "1000"))
        )

        return ScheduledTask(
            name = "京东签到",
            executeTime = "08:00",
            commands = commands,
            isRepeating = true
        )
    }

    /**
     * 创建自定义游戏辅助任务
     * 示例：某个游戏的日常任务
     */
    fun createGameDailyTask(): ScheduledTask {
        val commands = listOf(
            TaskCommand(CommandType.OPEN_APP, mapOf("package" to "com.example.game")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "5000")),
            // 点击日常任务
            TaskCommand(CommandType.CLICK, mapOf("x" to "800", "y" to "200")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "2000")),
            // 领取奖励
            TaskCommand(CommandType.CLICK_TEXT, mapOf("text" to "领取")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "1000")),
            TaskCommand(CommandType.CLICK_TEXT, mapOf("text" to "确定")),
            TaskCommand(CommandType.WAIT, mapOf("time" to "1000")),
            // 返回主界面
            TaskCommand(CommandType.BACK, emptyMap())
        )

        return ScheduledTask(
            name = "游戏日常任务",
            executeTime = "20:00",
            commands = commands,
            isRepeating = true
        )
    }

    /**
     * 获取所有示例任务
     */
    fun getAllExampleTasks(): List<ScheduledTask> {
        return listOf(
            createWechatCheckInTask(),
            createAntForestTask(),
            createJDCheckInTask(),
            createGameDailyTask()
        )
    }

    /**
     * 常用应用包名映射
     */
    val commonAppPackages = mapOf(
        "微信" to "com.tencent.mm",
        "支付宝" to "com.eg.android.AlipayGphone",
        "京东" to "com.jingdong.app.mall",
        "淘宝" to "com.taobao.taobao",
        "抖音" to "com.ss.android.ugc.aweme",
        "QQ" to "com.tencent.mobileqq",
        "美团" to "com.sankuai.meituan",
        "饿了么" to "me.ele.app",
        "百度" to "com.baidu.searchbox",
        "网易云音乐" to "com.netease.cloudmusic",
        "哔哩哔哩" to "tv.danmaku.bili",
        "今日头条" to "com.ss.android.article.news"
    )

    /**
     * 常用操作文本
     */
    val commonTexts = listOf(
        "签到", "立即签到", "每日签到", "打卡",
        "领取", "立即领取", "免费领取", "领取奖励",
        "确定", "确认", "取消", "返回",
        "开始", "继续", "下一步", "完成",
        "我的", "首页", "发现", "消息"
    )
}
