package com.example.adkstudy

import com.google.adk.kt.agents.Instruction
import com.google.adk.kt.agents.LlmAgent
import com.google.adk.kt.models.Gemini

/**
 * Created by dumingwei on 2026/07/06
 * Desc: Agent Team 示例定义
 *
 * 参考 ADK 教程 Step 3: Building an Agent Team
 * https://adk.dev/tutorials/agent-team/#step-3-building-an-agent-team-delegation-for-greetings-farewells
 *
 * 团队结构：
 *   rootAgent (weather_agent_team)
 *     ├── greeting_agent   ← 处理问候 (Hi / Hello)
 *     └── farewell_agent   ← 处理告别 (Bye / Goodbye)
 *
 * rootAgent 自身处理天气查询，并根据用户意图将问候/告别委托给子 Agent。
 * 这展示了 ADK 的"自动委托 (Auto Flow)"能力：子 Agent 的 description 字段
 * 是 rootAgent 决定是否委托的核心依据。
 */
object AgentTeamAgent {

    // ── 子 Agent：专门处理问候 ────────────────────────────────────────────
    private val greetingAgent = LlmAgent(
        name = "greeting_agent",
        model = Gemini(name = "gemini-flash-latest", apiKey = BuildConfig.GOOGLE_API_KEY),
        // description 至关重要：rootAgent 的 LLM 靠它决定是否委托
        description = "Handles simple greetings and hellos using the 'sayHello' tool.",
        instruction = Instruction(
            "You are the Greeting Agent. Your ONLY task is to provide a friendly greeting " +
                "using the 'sayHello' tool. " +
                "If the user provides their name, extract it and pass it to the tool; " +
                "otherwise pass 'friend'. " +
                "Do not engage in any other conversation or tasks."
        ),
        tools = GreetingService().generatedTools()
    )

    // ── 子 Agent：专门处理告别 ────────────────────────────────────────────
    private val farewellAgent = LlmAgent(
        name = "farewell_agent",
        model = Gemini(name = "gemini-flash-latest", apiKey = BuildConfig.GOOGLE_API_KEY),
        description = "Handles simple farewells and goodbyes using the 'sayGoodbye' tool.",
        instruction = Instruction(
            "You are the Farewell Agent. Your ONLY task is to provide a polite goodbye " +
                "message using the 'sayGoodbye' tool when the user indicates they are leaving " +
                "(e.g. 'bye', 'goodbye', 'see you', 'thanks bye'). " +
                "Do not perform any other actions."
        ),
        tools = FarewellService().generatedTools()
    )

    // ── 根 Agent：协调者，自行处理天气，将问候/告别委托给子 Agent ──────────
    val rootAgent = LlmAgent(
        name = "weather_agent_team",
        model = Gemini(name = "gemini-flash-latest", apiKey = BuildConfig.GOOGLE_API_KEY),
        description = "The main coordinator agent. Handles weather requests and delegates greetings/farewells to specialists.",
        instruction = Instruction(
            "You are the main Weather Agent coordinating a small team of specialist agents. " +
                "Your primary responsibility is providing weather information. " +
                "Use the 'getWeather' tool ONLY for specific weather requests (e.g. 'weather in London'). " +
                "You have specialized sub-agents:\n" +
                "  1. 'greeting_agent': Handles simple greetings like 'Hi', 'Hello', 'Hey'. Delegate to it.\n" +
                "  2. 'farewell_agent': Handles farewells like 'Bye', 'Goodbye', 'See you'. Delegate to it.\n" +
                "Analyze the user's query:\n" +
                "  - Greeting  → delegate to 'greeting_agent'\n" +
                "  - Farewell  → delegate to 'farewell_agent'\n" +
                "  - Weather   → handle yourself with 'getWeather'\n" +
                "  - Other     → politely state you cannot help with that"
        ),
        // rootAgent 只保留天气工具；问候/告别由子 Agent 的工具处理
        tools = MultiToolService().generatedTools(),
        subAgents = listOf(greetingAgent, farewellAgent)
    )
}
