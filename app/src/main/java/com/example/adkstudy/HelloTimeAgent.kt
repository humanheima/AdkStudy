package com.example.adkstudy

import com.google.adk.kt.agents.Instruction
import com.google.adk.kt.agents.LlmAgent
import com.google.adk.kt.models.Gemini

/**
 * Created by dumingwei on 2026/07/04
 * Desc: 获取时间的agent
 */
object HelloTimeAgent {

    val rootAgent = LlmAgent(
        name = "HelloTimeAgent",
        description = "获取时间的agent",
        model = Gemini(name = "gemini-flash-latest", apiKey = BuildConfig.GOOGLE_API_KEY),
        instruction = Instruction("你是一个乐于助人的助手，负责告诉用户指定城市的当前时间。必须使用 'getCurrentTime' 工具。")
        ,
        tools = TimeService().generatedTools()

    )

}