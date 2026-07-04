package com.example.adkstudy

import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.adk.kt.runners.InMemoryRunner
import com.google.adk.kt.sessions.InMemorySessionService
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.Part
import com.google.adk.kt.types.Role
import com.google.android.material.button.MaterialButton
import com.google.android.material.textview.MaterialTextView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/**
 * Created by dumingwei on 2026/6/30
 * Desc:
 */
class MainActivity : AppCompatActivity() {

    private val sessionService = InMemorySessionService()
    private val runner by lazy {
        InMemoryRunner(
            agent = HelloTimeAgent.rootAgent,
            sessionService = sessionService
        )
    }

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
                runner.runAsync(
                    userId = "user-123",
                    sessionId = "session-123",
                    newMessage = Content(
                        role = Role.USER,
                        parts = listOf(Part(text = "上海现在几点了？"))
                    )
                )
                    .flowOn(Dispatchers.IO)
                    .collect { event ->
                        val text = event.content?.parts?.firstOrNull()?.text
                        if (!text.isNullOrBlank()) {
                            resultView.text = text
                            Log.d("Agent", text)
                        }
                    }
            }
        }
    }
}
