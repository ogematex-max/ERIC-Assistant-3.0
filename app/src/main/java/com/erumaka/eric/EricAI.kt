package com.erumaka.eric

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig

class EricAI {

    private var engine: Engine? = null
    private var conversation:
        com.google.ai.edge.litertlm.Conversation? = null

    @Synchronized
    fun initialize(modelPath: String): String {
        return try {
            close()

            val config = EngineConfig(
                modelPath = modelPath,
                backend = Backend.GPU()
            )

            val newEngine = Engine(config)
            newEngine.initialize()

            engine = newEngine
            conversation = newEngine.createConversation()

            "E.R.I.C. AI is ready."

        } catch (error: Exception) {
            close()
            "AI loading failed: ${error.message}"
        }
    }

    @Synchronized
    fun ask(question: String): String {
        return try {
            val activeConversation = conversation
                ?: return "Please load the AI model first."

            activeConversation.sendMessage(question).text

        } catch (error: Exception) {
            "I couldn't process that request: ${error.message}"
        }
    }

    @Synchronized
    fun close() {
        conversation?.close()
        conversation = null

        engine?.close()
        engine = null
    }
}
