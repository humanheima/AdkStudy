package com.example.adkstudy

import com.google.adk.kt.annotations.Param
import com.google.adk.kt.annotations.Tool

/**
 * Created by dumingwei on 2026/07/06
 * Desc: Agent Team 示例 —— 问候工具 (对应 ADK 教程 Step 3 中的 say_hello)
 *
 * 参考: https://adk.dev/tutorials/agent-team/
 */
class GreetingService {

    /**
     * 问候工具：向用户打招呼。
     * greeting_agent 会调用此工具，因此 docstring 要清晰描述参数含义，
     * 让 LLM 知道何时传入什么值。
     */
    @Tool
    fun sayHello(
        @Param("The name of the person to greet. Pass 'friend' if the user did not provide a name.")
        name: String
    ): String {
        return if (name.isBlank() || name.equals("friend", ignoreCase = true)) {
            "Hello there! Nice to meet you. How can I help you today?"
        } else {
            "Hello, $name! Nice to meet you. How can I help you today?"
        }
    }
}

/**
 * Agent Team 示例 —— 告别工具 (对应 ADK 教程 Step 3 中的 say_goodbye)
 */
class FarewellService {

    /**
     * 告别工具：向用户道别。
     */
    @Tool
    fun sayGoodbye(): String {
        return "Goodbye! Have a wonderful day. Feel free to come back if you need anything!"
    }
}
