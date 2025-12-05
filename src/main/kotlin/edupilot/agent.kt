package com.edupilot.edupilot

import com.edupilot.db.schema.ProjectRepository
import com.edupilot.db.schema.ProjectSchema
import com.edupilot.db.schema.Source
import com.edupilot.libs.genai.models.ChunkType
import com.edupilot.libs.genai.models.Config
import com.edupilot.libs.genai.models.GeminiAgent
import com.edupilot.libs.genai.models.Models
import com.edupilot.libs.getMimeType
import com.edupilot.libs.getTextResource
import java.io.File
import java.util.UUID

data class AgentState(
    var selectedProject: ProjectSchema? = null,
    var newSyllabus: String? = null,
    var currentSession: String? = null,
    var currentTopic: String? = null,
    var chatHistory: MutableList<Pair<String, String>> = mutableListOf()
)

object AgentConfig {
    const val AGENT_NAME = "Edupilot Agent"
    const val AGENT_DESCRIPTION = "This is a study companion agent that collects knowledge across internet and assemble to a better syllabus based on user pormpts."
    const val USER_ID = "user"
    const val SYLLABUS_INSTRUCTION_PATH = "instructions/syllabus.mapping.md"
    const val LEARN_INSTRUCTION_PATH = "instructions/learn.md"
    const val CHAT_INSTRUCTION_PATH = "instructions/chat.md"
}

class EdupilotAgent {
    private val projectRepository = ProjectRepository()
    private var state = AgentState()
    private var chatGeminiAgent: GeminiAgent? = null

    // Expose read-only view of selected project for UI
    val selectedProject: ProjectSchema?
        get() = state.selectedProject

    suspend fun selectProject(projectId: String): Boolean {
        val project = projectRepository.getProjectById(projectId)
        return if (project != null) {
            state.selectedProject = project
            true
        } else {
            false
        }
    }

    suspend fun createProject(project: ProjectSchema): Boolean {
        val p = projectRepository.createProject(project)
        return if (p) {
            selectProject(project._id)
            true
        } else {
            false
        }
    }

    suspend fun getAllProjects(): List<ProjectSchema> {
        return projectRepository.getAllProjects()
    }

    suspend fun addFileSource(file: File): Boolean {
        val project = state.selectedProject ?: return false
        
        val uploads = File("uploads")
        if (!uploads.exists()) uploads.mkdirs()
        val id = UUID.randomUUID().toString() + "." + file.extension
        val newFile = File(uploads, id)
        file.copyTo(newFile, overwrite = true)

        val source = Source(
            name = file.name,
            content = newFile.absolutePath,
            type = newFile.getMimeType()
        )
        projectRepository.addSource(project._id, source)
        project.sources.add(source)
        return true
    }

    suspend fun addTextSource(name: String, text: String): Boolean {
        val project = state.selectedProject ?: return false

        val source = Source(
            name = name,
            content = text,
            type = "text/plain"
        )
        projectRepository.addSource(project._id, source)
        project.sources.add(source)
        return true
    }

    suspend fun addImageSource(image: File): Boolean {
        val project = state.selectedProject ?: return false
        
        val uploads = File("uploads")
        if (!uploads.exists()) uploads.mkdirs()
        val id = UUID.randomUUID().toString() + "." + image.extension
        val newImage = File(uploads, id)
        image.copyTo(newImage, overwrite = true)

        val source = Source(
            name = image.name,
            content = newImage.absolutePath,
            type = newImage.getMimeType()
        )
        projectRepository.addSource(project._id, source)
        project.sources.add(source)
        return true
    }

    fun generateSyllabus(): String? {
        val project = state.selectedProject ?: return null
        
        val gemini = GeminiAgent(
            Config(
                model = Models.GEMINI_2_PRO,
                name = AgentConfig.AGENT_NAME,
                description = AgentConfig.AGENT_DESCRIPTION,
                instruction = getTextResource(AgentConfig.SYLLABUS_INSTRUCTION_PATH),
                search = true,
                userId = AgentConfig.USER_ID,
                sessionId = project._id,
                thinking = true
            )
        )
        project.sources.forEach { source ->
            gemini.addContent(source)
        }
        val res = gemini.generate()
        state.newSyllabus = res.text.replace("```json", "").replace("```", "")
        return state.newSyllabus
    }

    suspend fun loadNewSyllabus(): Boolean {
        val syllabus = state.newSyllabus ?: return false
        val project = state.selectedProject ?: return false

        val result = projectRepository.updateProjectSyllabus(project._id, syllabus)
        return if (result) {
            state.selectedProject = projectRepository.getProjectById(project._id)
            true
        } else {
            false
        }
    }

    suspend fun getProjectSyllabus(): String? {
        val project = state.selectedProject ?: return null
        return projectRepository.getSyllabus(project._id)
    }

    suspend fun generateTopic(topic: String, onChunk: ((ChunkType, String) -> Unit)? = null): String {
        val project = state.selectedProject ?: return ""
        
        state.currentSession = project._id + topic
        state.currentTopic = topic
        
        initChatAgent()
        
        val instruction = getTextResource(AgentConfig.LEARN_INSTRUCTION_PATH)
        val gemini = GeminiAgent(
            Config(
                model = Models.GEMINI_2_PRO,
                instruction = instruction,
                imageSearch = true,
                thinking = true,
                sessionId = state.currentSession!!,
                name = AgentConfig.AGENT_NAME,
                description = AgentConfig.AGENT_DESCRIPTION
            )
        )
        project.sources.forEach { source ->
            gemini.addContent(source)
        }

        gemini.addContent(Source(
            name = "Target Syllabus",
            content = "Target Syllabus:\n\n${project.syllabus}",
        ))

        gemini.addContent(Source(
            name = "Target Topic",
            content = "Target Topic:\n\n$topic",
        ))

        val response = gemini.generate(onChunk)
        return response.text
    }

    private fun initChatAgent() {
        val project = state.selectedProject
        val session = state.currentSession
        val topic = state.currentTopic
        
        if (project == null || session == null || topic == null) return

        chatGeminiAgent = GeminiAgent(Config(
            model = Models.GEMINI_2_FLASH,
            instruction = getTextResource(AgentConfig.CHAT_INSTRUCTION_PATH),
            search = true,
            userId = AgentConfig.USER_ID,
            sessionId = session,
            name = AgentConfig.AGENT_NAME,
            description = AgentConfig.AGENT_DESCRIPTION
        ))

        project.sources.forEach { source ->
            chatGeminiAgent!!.addContent(source)
        }

        chatGeminiAgent!!.addContent(Source(
            name = "Target Syllabus",
            content = "Target Syllabus:\n\n${project.syllabus}",
        ))

        chatGeminiAgent!!.addContent(Source(
            name = "Target Topic",
            content = "Target Topic:\n\n$topic",
        ))
    }

    suspend fun chat(prompt: String, onChunk: ((ChunkType, String) -> Unit)? = null): String {
        if (chatGeminiAgent == null) {
            initChatAgent()
        }

        if (chatGeminiAgent == null) return "Error: Agent not initialized (Select a topic first)"

        chatGeminiAgent!!.addContent(Source(
            name = "Prompt",
            content = prompt,
        ))

        val response = chatGeminiAgent!!.generate(onChunk)
        
        // Store history
        state.chatHistory.add(prompt to response.text)
        
        return response.text
    }

    fun selectTopic(topic: String) {
        val project = state.selectedProject ?: return
        state.currentTopic = topic
        state.currentSession = project._id + topic
        initChatAgent()
    }
    
    fun clearChatContext() {
        // To clear context, we basically re-initialize the agent with a new session ID or just reset it.
        // For now, let's just re-init with the same session but maybe we want a fresh start?
        // Actually, if we want to clear context, we should probably generate a new session ID or 
        // just re-create the agent. But the session ID is tied to project+topic.
        // So maybe we just re-init the agent.
        initChatAgent()
        state.chatHistory.clear()
    }
    
    fun getChatHistory(): List<Pair<String, String>> {
        return state.chatHistory.toList()
    }
}