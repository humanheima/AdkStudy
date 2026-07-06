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
        description = "multi_tool_agent",
        model = Gemini(name = "gemini-flash-latest", apiKey = BuildConfig.GOOGLE_API_KEY),
        instruction = Instruction("你是一个乐于助人的助手，负责告诉用户指定城市的当前时间和天气。"),
        tools = MultiToolService().generatedTools()
    )

}