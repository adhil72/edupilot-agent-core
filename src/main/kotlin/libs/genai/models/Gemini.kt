package com.edupilot.libs.genai.models

import com.edupilot.db.schema.Source
import com.edupilot.libs.Search
import com.google.adk.agents.LlmAgent
import com.google.adk.agents.RunConfig
import com.google.adk.artifacts.InMemoryArtifactService
import com.google.adk.events.Event
import com.google.adk.runner.Runner
import com.google.adk.sessions.InMemorySessionService
import com.google.adk.tools.FunctionTool
import com.google.adk.tools.GoogleSearchTool
import com.google.genai.types.Content
import com.google.genai.types.Part
import java.io.File
import java.util.*
import kotlin.jvm.optionals.getOrNull


class Models {
   companion object{
       val GEMINI_2_PRO = "gemini-2.5-pro"
       val GEMINI_2_FLASH = "gemini-2.5-flash"
   }
}

enum class ChunkType {
    TEXT,
    THINKING
}

data class Config(
    val name: String = "Edupilot Agent",
    val description: String = "Edupilot Agent",
    val instruction: String = "chatbot",
    val model: String = Models.GEMINI_2_FLASH,
    val userId: String = "user",
    val sessionId: String = "session",
    val search: Boolean = false,
    val imageSearch: Boolean = false,
    val thinking: Boolean = false
)

data class GeminiResponse(val text: String,val thought: String)

class GeminiAgent(val config: Config) {
    val baseAgent: LlmAgent;
    init {
        val aBuilder = LlmAgent.builder()
            .name(config.name)
            .description(config.description)
            .instruction(config.instruction)
            .model(config.model)

        val tools = mutableListOf<Any>()
        if (config.imageSearch){
            tools.add(FunctionTool.create(Tools, "searchImage"))
        }

        if (config.search) {
            tools.add(GoogleSearchTool())
        }
        
        // Add any extra tools from config if we add that capability later
        // For now, this is cleaner than before but still somewhat hardcoded to config flags.
        // To make it truly dynamic, we'd pass a list of tools in Config.
        
        if (tools.isNotEmpty()) {
            aBuilder.tools(tools)
        }

        baseAgent = aBuilder.build()
    }

    val artifactService = InMemoryArtifactService()


    val runner = Runner(baseAgent, config.name, artifactService, InMemorySessionService())

    fun addContent(source: Source) {
        val session = runner.sessionService()
            .getSession(config.name, config.userId, config.sessionId, Optional.empty())
            .blockingGet()
            ?: runner.sessionService().createSession(config.name, config.userId, null, config.sessionId).blockingGet()

        if (source.type == "text/plain") {
            val text = source.content
            val content = Content.builder()
                .parts(Part.fromText(text))
                .role("user")
                .build()

            val event = Event.builder()
                .author("user")
                .content(content)
                .build()
            runner.sessionService().appendEvent(session, event).blockingGet()
        } else {
            val file = File(source.content)
            val fileBytes = file.readBytes()
            val mimeType = source.type
            val filename = source.name

            val artifactPart = Part.fromBytes(fileBytes, mimeType)

            runner.artifactService()
                .saveArtifact(
                    config.name,
                    config.userId,
                    config.sessionId,
                    filename,
                    artifactPart
                )
                .blockingGet()

            val content = Content.builder()
                .parts(artifactPart)
                .role("user")
                .build()

            val event = Event.builder()
                .author("user")
                .content(content)
                .build()
            runner.sessionService().appendEvent(session, event).blockingGet()
        }
    }

    fun generate(onChunk: ((ChunkType, String) -> Unit)? = null): GeminiResponse {
        val runConfig = RunConfig.builder()
            .setStreamingMode(RunConfig.StreamingMode.SSE)
            .build()

        val session = runner.sessionService()
            .getSession(config.name, config.userId, config.sessionId, Optional.empty())
            .blockingGet()
            ?: runner.sessionService().createSession(config.name, config.userId, null, config.sessionId).blockingGet()

        // This is the correct way

        val run = runner.runAsync(session, Content.builder().apply {
            parts(listOf(
                Part.builder().text("Generate").build()
            ))
        }.build(), runConfig)

        var finalText = ""
        var finalThought = ""

        run.subscribe { event ->
            val isPartial = event.partial().getOrNull() ?: false
            if(isPartial) event.content().get().parts().get().forEach { p ->
                val text = p.text().getOrNull()
                val thinking = p.thought().getOrNull() ?: false

                if (text != null) {
                    if (thinking) {
                        onChunk?.invoke(ChunkType.THINKING, text)
                        finalThought += text
                    } else {
                        onChunk?.invoke(ChunkType.TEXT, text)
                        finalText += text
                    }
                }
            }
        }

        return GeminiResponse(finalText, finalThought)
    }}