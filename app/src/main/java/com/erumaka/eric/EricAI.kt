package com.erumaka.eric

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Conversation

class EricAI(private val context: Context) {

    private var engine: Engine? = null
    private var conversation: Conversation? = null

    fun initialize(
        modelPath: String,
        onReady: (Boolean, String) -> Unit
    ) {
        Thread {
            try {
                val config = EngineConfig(
                    modelPath = modelPath,
                    backend = Backend.GPU(),
                    cacheDir = context.cacheDir.absolutePath
                )

                val newEngine = Engine(config)
                newEngine.initialize()

                val newConversation = newEngine.createConversation()

                engine = newEngine
                conversation = newConversation

                onReady(true, "E.R.I.C. AI is ready.")

            } catch (error: Exception) {
                onReady(
                    false,
                    error.message ?: "AI initialization failed."
                )
            }
        }.start()
    }

    fun ask(
        question: String,
        onResponse: (String) -> Unit
    ) {
        Thread {
            try {
                val activeConversation = conversation
                    ?: throw IllegalStateException("Load the AI model first.")

                val response = activeConversation.sendMessage(question)

                onResponse(response.toString())

            } catch (error: Exception) {
                onResponse(
                    "I couldn't process that request: ${error.message}"
                )
            }
        }.start()
    }

    fun close() {
        conversation?.close()
        conversation = null

        engine?.close()
        engine = null
    }
}
