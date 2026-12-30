package com.erumaka.eric

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig

class EricAI {

private var engine: Engine? = null
private var conversation: com.google.ai.edge.litertlm.Conversation? = null

fun initialize(modelPath: String): String {
    return try {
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
        "AI initialization failed: ${error.message}"
    }
}

fun ask(question: String): String {
    return try {
        val activeConversation = conversation
            ?: return "Please load the AI model first."

        activeConversation.sendMessage(question).toString()

    } catch (error: Exception) {
        "I couldn't process that request: ${error.message}"
    }
}

fun close() {
    conversation?.close()
    conversation = null

    engine?.close()
    engine = null
}

}
