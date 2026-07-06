package com.example.adkstudy

import android.os.Bundle
import android.util.Log
import android.view.inputmethod.EditorInfo
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import com.google.adk.kt.runners.InMemoryRunner
import com.google.adk.kt.sessions.InMemorySessionService
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.Part
import com.google.adk.kt.types.Role
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/**
 * Created by dumingwei on 2026/07/06
 * Desc: Agent Team 功能演示 Activity
 *
 * 演示 ADK 的多 Agent 协作（自动委托）能力：
 *   - 发送问候 → 委托给 greeting_agent（调用 sayHello 工具）
 *   - 询问天气 → rootAgent 自行处理（调用 getWeather 工具）
 *   - 发送告别 → 委托给 farewell_agent（调用 sayGoodbye 工具）
 *
 * 参考：https://adk.dev/tutorials/agent-team/
 */
class AgentTeamActivity : AppCompatActivity() {

    private val TAG = "AgentTeamActivity"

    private val sessionService = InMemorySessionService()
    private val runner by lazy {
        InMemoryRunner(
            agent = AgentTeamAgent.rootAgent,
            sessionService = sessionService
        )
    }

    private val userId = "user-team-demo"
    private val sessionId = "session-team-demo"

    // 对话历史，追加展示
    private val chatHistory = StringBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_agent_team)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.scrollChat)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            insets
        }

        supportActionBar?.title = getString(R.string.agent_team_title)

        val tvChat = findViewById<TextView>(R.id.tvChat)
        val etInput = findViewById<EditText>(R.id.etInput)
        val btnSend = findViewById<Button>(R.id.btnSend)

        // ── 快捷按钮 ──────────────────────────────────────────────────────────
        findViewById<Button>(R.id.btnGreeting).setOnClickListener {
            sendMessage("Hello! My name is Alex.", tvChat, btnSend)
        }
        findViewById<Button>(R.id.btnFarewell).setOnClickListener {
            sendMessage("Thanks, bye!", tvChat, btnSend)
        }
        findViewById<Button>(R.id.btnWeather).setOnClickListener {
            sendMessage("What is the weather in Shanghai?", tvChat, btnSend)
        }

        // ── 自定义输入 ────────────────────────────────────────────────────────
        btnSend.setOnClickListener {
            val text = etInput.text?.toString()?.trim() ?: return@setOnClickListener
            if (text.isNotEmpty()) {
                etInput.setText("")
                sendMessage(text, tvChat, btnSend)
            }
        }
        etInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                btnSend.performClick()
                true
            } else false
        }
    }

    /**
     * 发送一条消息到 Agent Team，并将对话追加到 [tvChat]。
     */
    private fun sendMessage(userText: String, tvChat: TextView, btnSend: Button) {
        btnSend.isEnabled = false

        // 追加用户消息
        chatHistory.appendLine("👤 $userText")
        chatHistory.appendLine("🤖 ...")
        tvChat.text = chatHistory.toString()
        scrollToBottom()

        lifecycleScope.launch {
            var agentReply = ""
            runner.runAsync(
                userId = userId,
                sessionId = sessionId,
                newMessage = Content(
                    role = Role.USER,
                    parts = listOf(Part(text = userText))
                )
            )
                .flowOn(Dispatchers.IO)
                .catch { e ->
                    agentReply = "Error: ${e.message}"
                    Log.e(TAG, "sendMessage error", e)
                }
                .collect { event ->
                    val text = event.content?.parts?.firstOrNull()?.text
                    if (!text.isNullOrBlank()) {
                        agentReply = text
                        Log.d(TAG, "Agent reply: $text")
                    }
                }

            // 替换占位符 "🤖 ..." 为真实回复
            val placeholder = "🤖 ...\n"
            val idx = chatHistory.lastIndexOf(placeholder)
            if (idx >= 0) {
                chatHistory.replace(idx, idx + placeholder.length, "🤖 $agentReply\n")
            }
            chatHistory.appendLine()  // 空行分隔每轮对话
            tvChat.text = chatHistory.toString()
            scrollToBottom()
            btnSend.isEnabled = true
        }
    }

    private fun scrollToBottom() {
        val scrollView = findViewById<android.widget.ScrollView>(R.id.scrollChat)
        scrollView.post { scrollView.fullScroll(android.widget.ScrollView.FOCUS_DOWN) }
    }
}
