package com.edupilot

import com.edupilot.db.connectToMongoDB
import com.edupilot.db.schema.ProjectSchema
import com.edupilot.edupilot.EdupilotAgent
import com.edupilot.libs.FilePicker
import com.edupilot.libs.input
import com.edupilot.libs.genai.models.ChunkType
import java.io.File

object AnsiColor {
    const val RESET = "\u001B[0m"
    const val RED = "\u001B[31m"
    const val GREEN = "\u001B[32m"
    const val YELLOW = "\u001B[33m"
    const val BLUE = "\u001B[34m"
    const val PURPLE = "\u001B[35m"
    const val CYAN = "\u001B[36m"
    const val WHITE = "\u001B[37m"
    const val BOLD = "\u001B[1m"
}

fun printSuccess(msg: String) = println("${AnsiColor.GREEN}✓ $msg${AnsiColor.RESET}")
fun printError(msg: String) = println("${AnsiColor.RED}✗ $msg${AnsiColor.RESET}")
fun printInfo(msg: String) = println("${AnsiColor.CYAN}ℹ $msg${AnsiColor.RESET}")
fun printHeader(msg: String) = println("\n${AnsiColor.BOLD}${AnsiColor.PURPLE}=== $msg ===${AnsiColor.RESET}")

suspend fun main(args: Array<String>) {
    connectToMongoDB()

    val agent = EdupilotAgent()

    println("\n${AnsiColor.BOLD}${AnsiColor.BLUE}Welcome to Edupilot Agent CLI${AnsiColor.RESET}")

    while (true) {
        showMenu(agent)
        print("\n${AnsiColor.YELLOW}Option: ${AnsiColor.RESET}")
        val input = readlnOrNull()?.toIntOrNull()

        if (input == null) {
            break
        }

        when (input) {
            0 -> println("Exiting...")
            1 -> createNewProject(agent)
            2 -> listAllProjects(agent)
            3 -> selectExistingProject(agent)
            4 -> addFileSource(agent)
            5 -> addTextSource(agent)
            6 -> addImageSource(agent)
            7 -> viewProjectSources(agent)
            8 -> generateSyllabus(agent)
            9 -> loadNewSyllabus(agent)
            10 -> getProjectSyllabus(agent)
            11 -> showTopic(agent)
            12 -> chatLoop(agent)
            13 -> selectTopic(agent)
            99 -> {
                println("Exiting...")
                return
            }
            else -> printError("Invalid option. Please try again.")
        }
        if (input == 0) break
    }
}

fun showMenu(agent: EdupilotAgent) {
    val selectedInfo = if (agent.selectedProject != null) {
        "${AnsiColor.GREEN}[Selected: ${agent.selectedProject!!.title} (${agent.selectedProject!!.sources.size} sources)]${AnsiColor.RESET}"
    } else {
        "${AnsiColor.RED}[No project selected]${AnsiColor.RESET}"
    }

    val menu = """
        
        $selectedInfo

        ${AnsiColor.BOLD}Main Menu${AnsiColor.RESET}
        1. Create new project
        2. List all projects
        3. Select project
        4. Add file source
        5. Add text source
        6. Add image source
        7. View project sources
        8. Generate syllabus
        9. Load new syllabus
        10. Get project syllabus
        11. Show topic (Learn)
        12. Chat
        13. Select topic
        0. Exit
    """.trimIndent()

    println(menu)
}

suspend fun showTopic(agent: EdupilotAgent){
    printHeader("Topic Mapping")
    val topic = input("Enter topic: ")
    printInfo("Generating topic content... (this may take a while)")
    
    val res = agent.generateTopic(topic) { type, chunk ->
        if (type == ChunkType.THINKING) {
            print("${AnsiColor.CYAN}$chunk${AnsiColor.RESET}")
        } else {
            print(chunk)
        }
    }
    println()
    printSuccess("Topic generated.")
}

suspend fun createNewProject(agent: EdupilotAgent) {
    printHeader("Create New Project")
    val project = ProjectSchema(
        _id = input("Project ID: "),
        title = input("Project Title: "),
        description = input("Project Description: ")
    )
    if (agent.createProject(project)) {
        printSuccess("Project created and selected successfully!")
    } else {
        printError("Failed to create project")
    }
}

suspend fun getProjectSyllabus(agent: EdupilotAgent) {
    val syllabus = agent.getProjectSyllabus()
    printHeader("Syllabus")
    println(syllabus ?: "No syllabus found")
    if (syllabus != null) {
        File("syllabus.json").writeText(syllabus)
        printInfo("Syllabus saved to syllabus.json")
    }
}

suspend fun listAllProjects(agent: EdupilotAgent) {
    printHeader("All Projects")
    val list = agent.getAllProjects()
    if (list.isEmpty()) {
        println("No projects found")
    } else {
        list.forEach {
            println("${AnsiColor.BOLD}${it.title}${AnsiColor.RESET} (ID: ${it._id})")
            println("Description: ${it.description}")
            println("Sources: ${it.sources.size}")
            println("Created: ${it.createdAt}")
            println("---")
        }
    }
}

suspend fun selectExistingProject(agent: EdupilotAgent) {
    printHeader("Select Project")
    val projectId = input("Project ID: ")
    if (agent.selectProject(projectId)) {
        printSuccess("Project selected: ${agent.selectedProject?.title}")
    } else {
        printError("Project not found")
    }
}

suspend fun addFileSource(agent: EdupilotAgent) {
    if (agent.selectedProject == null) {
        printError("No project selected. Please select a project first.")
        return
    }
    printHeader("Add File Source")
    FilePicker.pickFiles()?.let { files ->
        files.forEach {
            if (agent.addFileSource(it)) {
                printSuccess("File added: ${it.name}")
            } else {
                printError("Failed to add file: ${it.name}")
            }
        }
    } ?: printError("No file selected")
}

suspend fun addTextSource(agent: EdupilotAgent) {
    if (agent.selectedProject == null) {
        printError("No project selected. Please select a project first.")
        return
    }
    printHeader("Add Text Source")
    val name = input("Source name: ")
    println("Enter text content (press Enter, then type 'END' on a new line to finish):")
    val textLines = mutableListOf<String>()
    while (true) {
        val line = readlnOrNull() ?: break
        if (line.trim().uppercase() == "END") break
        textLines.add(line)
    }
    val text = textLines.joinToString("\n")
    if (agent.addTextSource(name, text)) {
        printSuccess("Text source added: $name")
    } else {
        printError("Failed to add text source")
    }
}

suspend fun addImageSource(agent: EdupilotAgent) {
    if (agent.selectedProject == null) {
        printError("No project selected. Please select a project first.")
        return
    }
    printHeader("Add Image Source")
    FilePicker.pickFile()?.let {
        if (agent.addImageSource(it)) {
            printSuccess("Image added: ${it.name}")
        } else {
            printError("Failed to add image")
        }
    } ?: printError("No file selected")
}

fun viewProjectSources(agent: EdupilotAgent) {
    if (agent.selectedProject == null) {
        printError("No project selected. Please select a project first.")
        return
    }
    printHeader("Project Sources")
    val sources = agent.selectedProject!!.sources
    if (sources.isEmpty()) {
        println("No sources added yet")
    } else {
        sources.forEachIndexed { index, source ->
            println("${index + 1}. ${AnsiColor.BOLD}${source.name}${AnsiColor.RESET}")
            println("   Type: ${source.type}")
            if (source.type == "text/plain" || source.type == "text") {
                println("   Content: ${source.content.take(50)}${if (source.content.length > 50) "..." else ""}")
            } else {
                println("   Path: ${source.content}")
            }
            println()
        }
    }
}

fun generateSyllabus(agent: EdupilotAgent) {
    if (agent.selectedProject == null) {
        printError("No project selected. Please select a project first.")
        return
    }
    if (agent.selectedProject!!.sources.isEmpty()) {
        printError("No sources added. Please add sources first.")
        return
    }
    printHeader("Generating Syllabus")
    printInfo("Using ${agent.selectedProject!!.sources.size} source(s)...")
    val syllabus = agent.generateSyllabus()
    if (syllabus != null) {
        printSuccess("Syllabus generation completed")
        println("\n$syllabus\n")
    } else {
        printError("Failed to generate syllabus")
    }
}

suspend fun loadNewSyllabus(agent: EdupilotAgent) {
    if (agent.loadNewSyllabus()) {
        printSuccess("Syllabus saved successfully")
    } else {
        printError("Failed to save syllabus (or no syllabus generated)")
    }
}

suspend fun chatLoop(agent: EdupilotAgent) {
    printHeader("Chat Mode")
    printInfo("Type 'exit' to return to menu.")
    printInfo("Type '/clear' to clear context.")
    printInfo("Type '/export' to save chat history.")
    
    while (true) {
        print("\n${AnsiColor.GREEN}You: ${AnsiColor.RESET}")
        val prompt = readlnOrNull() ?: break
        
        when (prompt.trim().lowercase()) {
            "exit" -> break
            "/clear" -> {
                agent.clearChatContext()
                printSuccess("Context cleared.")
                continue
            }
            "/export" -> {
                val history = agent.getChatHistory()
                if (history.isEmpty()) {
                    printInfo("No chat history to export.")
                } else {
                    val file = File("chat_history_${System.currentTimeMillis()}.md")
                    val content = StringBuilder("# Chat History\n\n")
                    history.forEach { (user, ai) ->
                        content.append("**You**: $user\n\n")
                        content.append("**Agent**: $ai\n\n---\n\n")
                    }
                    file.writeText(content.toString())
                    printSuccess("Chat history saved to ${file.name}")
                }
                continue
            }
        }
        
        print("${AnsiColor.BLUE}Agent: ${AnsiColor.RESET}")
        val res = agent.chat(prompt) { type, chunk ->
             if (type == ChunkType.THINKING) {
                print("${AnsiColor.CYAN}$chunk${AnsiColor.RESET}") 
            } else {
                print(chunk)
            }
        }
        // If streaming wasn't used or we want to ensure newline
        println() 
    }
}

suspend fun selectTopic(agent: EdupilotAgent) {
    printHeader("Select Topic")
    val topic = input("Topic: ")
    agent.selectTopic(topic)
    printSuccess("Topic selected: $topic")
}