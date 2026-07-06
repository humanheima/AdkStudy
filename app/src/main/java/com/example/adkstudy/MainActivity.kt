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
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Created by dumingwei on 2026/6/30
 * Desc:
 */
class MainActivity : AppCompatActivity() {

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
                execute("上海现在几点了？", resultView)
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

        // Weather query button
        val weatherButton = findViewById<MaterialButton>(R.id.btnQueryWeather)
        val weatherResultView = findViewById<MaterialTextView>(R.id.tvWeatherResult)
        weatherButton.setOnClickListener {
            weatherButton.isEnabled = false
            weatherResultView.text = getString(R.string.weather_fetching)
            lifecycleScope.launch {
                val weatherText = fetchWeather("Shanghai")
                weatherResultView.text = weatherText
                weatherButton.isEnabled = true
            }
        }
    }

    private suspend fun execute(text: String, resultView: MaterialTextView?) {
        runner.runAsync(
            userId = "user-123",
            sessionId = "session-123",
            newMessage = Content(
                role = Role.USER,
                parts = listOf(Part(text = text))
            )
        )
            .flowOn(Dispatchers.IO)
            .collect { event ->
                val text = event.content?.parts?.firstOrNull()?.text
                if (!text.isNullOrBlank()) {
                    resultView?.text = text
                    Log.d("Agent", text)
                }
            }
    }

    private suspend fun fetchWeather(location: String): String {
        return withContext(Dispatchers.IO) {
            try {
                val encoded = URLEncoder.encode(location, "utf-8")
                val url = URL("https://wttr.in/$encoded?format=3")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.requestMethod = "GET"
                conn.inputStream.bufferedReader().use { it.readText() }
            } catch (e: Exception) {
                "获取天气失败: ${e.message}"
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
