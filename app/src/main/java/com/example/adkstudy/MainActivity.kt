package com.example.adkstudy

import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.adk.kt.agents.Instruction
import com.google.adk.kt.agents.LlmAgent
import com.google.adk.kt.models.mlkit.GenaiPrompt
import com.google.adk.kt.runners.InMemoryRunner
import com.google.adk.kt.sessions.InMemorySessionService
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.Part
import com.google.adk.kt.types.Role
import com.google.adk.kt.utils.mlkit.GenerativeModelHelpers
import com.google.android.material.button.MaterialButton
import com.google.android.material.textview.MaterialTextView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Created by dumingwei on 2026/6/30
 * Desc:
 */
class MainActivity : AppCompatActivity() {

    private val TAG = "MainActivity"

    private val sessionService = InMemorySessionService()
    private val onDeviceSessionService = InMemorySessionService()
    private val runner by lazy {
        InMemoryRunner(
            agent = HelloTimeAgent.rootAgent,
            sessionService = sessionService
        )
    }

    @Volatile
    private var onDeviceRunner: InMemoryRunner? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val resultView = findViewById<MaterialTextView>(R.id.tvAgentResult)
        findViewById<MaterialButton>(R.id.btnRunAgent).setOnClickListener {
            lifecycleScope.launch {
                execute("上海现在几点了？")
            }
        }

        val onDeviceButton = findViewById<MaterialButton>(R.id.btnRunOnDeviceAgent)
        onDeviceButton.setOnClickListener {
            onDeviceButton.isEnabled = false
            resultView.text = getString(R.string.on_device_initializing)
            lifecycleScope.launch {
                try {
                    val localRunner = withContext(Dispatchers.IO) { getOnDeviceRunner() }
                    localRunner.runAsync(
                        userId = "user-123",
                        sessionId = "on-device-session-123",
                        newMessage = Content(
                            role = Role.USER,
                            parts = listOf(Part(text = "请用一句话介绍你自己。"))
                        )
                    ).flowOn(Dispatchers.IO)
                        .collect { event ->
                            val text = event.content?.parts?.firstOrNull()?.text
                            if (!text.isNullOrBlank()) {
                                resultView.text = text
                                Log.d("OnDeviceAgent", text)
                            }
                        }
                } catch (e: IllegalStateException) {
                    Log.e("OnDeviceAgent", "On-device model unavailable", e)
                    resultView.text = getString(
                        R.string.on_device_unavailable,
                        e.message ?: "unknown"
                    )
                } finally {
                    onDeviceButton.isEnabled = true
                }
            }
        }

        // Agent Team 入口
        findViewById<MaterialButton>(R.id.btnAgentTeam).setOnClickListener {
            startActivity(android.content.Intent(this, AgentTeamActivity::class.java))
        }

        // Weather query button
        val weatherButton = findViewById<MaterialButton>(R.id.btnQueryWeather)
        weatherButton.setOnClickListener {
            weatherButton.isEnabled = false
            lifecycleScope.launch {
                execute("shanghai 天气怎么样")
            }
        }
    }

    private suspend fun execute(text: String) {
        val resultView = findViewById<MaterialTextView>(R.id.tvAgentResult)
        resultView.text = "正在执行，请稍候..."
        runner.runAsync(
            userId = "user-123",
            sessionId = "session-123",
            newMessage = Content(
                role = Role.USER,
                parts = listOf(Part(text = text), Part("使用 getWeather 工具，回答不需要转化成中文"))
            )
        )
            .flowOn(Dispatchers.IO)
            .catch {
                resultView?.text = it.message
                Log.d(TAG, "execute: error = ${it.message}")
            }
            .collect { event ->
                val text = event.content?.parts?.firstOrNull()?.text
                if (!text.isNullOrBlank()) {
                    resultView?.text = text
                    Log.d("Agent", text)
                }
            }
    }

    private suspend fun getOnDeviceRunner(): InMemoryRunner {
        onDeviceRunner?.let { return it }
        val generativeModel = GenerativeModelHelpers.initGenerativeModel()
        val onDeviceModel = GenaiPrompt.create(
            generativeModel = generativeModel,
            name = "gemini-nano"
        )
        val agent = LlmAgent(
            name = "on_device_agent",
            model = onDeviceModel,
            instruction = Instruction("你是一个完全在设备上运行的助手。")
        )
        val createdRunner = InMemoryRunner(
            agent = agent,
            sessionService = onDeviceSessionService
        )
        onDeviceRunner = createdRunner
        return createdRunner
    }
}
