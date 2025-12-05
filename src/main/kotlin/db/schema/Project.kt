package com.edupilot.db.schema

import com.edupilot.db.DbConfig
import com.mongodb.kotlin.client.coroutine.MongoCollection
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.toList
import org.bson.Document
import java.time.Instant
import java.util.UUID.randomUUID

data class Source(
    val name: String,
    val content: String,
    val type: String = "text/plain"
)

data class Syllabus(
    val id: String,
    val title: String,
    val description: String,
    val children: List<Syllabus>
)

data class ProjectSchema (
    val _id: String = randomUUID().toString(),
    val title: String = "New Project",
    val description: String = "",
    val sources : MutableList<Source> = mutableListOf(),
    val syllabus: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now()
)

class ProjectRepository(){
    val projectCollection: MongoCollection<ProjectSchema>
    val documentCollection: MongoCollection<Document>

    init {
        val db = DbConfig.db!!
        projectCollection = db.getCollection("projects", ProjectSchema::class.java)
        documentCollection = db.getCollection("projects", Document::class.java)
    }

    suspend fun getAllProjects(): List<ProjectSchema> {
        // Use document collection to handle mixed syllabus types
        val documents = documentCollection.find().toList()
        return documents.mapNotNull { doc ->
            try {
                // Convert syllabus field to string if it's not already
                val syllabusValue = doc.get("syllabus")
                val syllabusString = when (syllabusValue) {
                    is String -> syllabusValue
                    is Document -> syllabusValue.toJson()
                    null -> null
                    else -> syllabusValue.toString()
                }

                ProjectSchema(
                    _id = doc.getString("_id") ?: return@mapNotNull null,
                    title = doc.getString("title") ?: "New Project",
                    description = doc.getString("description") ?: "",
                    sources = (doc.get("sources") as? List<*>)?.mapNotNull { source ->
                        (source as? Document)?.let {
                            Source(
                                name = it.getString("name") ?: "",
                                content = it.getString("content") ?: "",
                                type = it.getString("type") ?: "text/plain"
                            )
                        }
                    }?.toMutableList() ?: mutableListOf(),
                    syllabus = syllabusString,
                    createdAt = doc.getDate("createdAt")?.toInstant() ?: Instant.now(),
                    updatedAt = doc.getDate("updatedAt")?.toInstant() ?: Instant.now()
                )
            } catch (e: Exception) {
                println("Error parsing project ${doc.getString("_id")}: ${e.message}")
                null
            }
        }
    }

    suspend fun createProject(project: ProjectSchema): Boolean = projectCollection.insertOne(project).wasAcknowledged()

    suspend fun getProjectById(id: String): ProjectSchema? {
        val doc = documentCollection.find(Document().apply { append("_id", id) }).firstOrNull()
        return doc?.let {
            try {
                val syllabusValue = it.get("syllabus")
                val syllabusString = when (syllabusValue) {
                    is String -> syllabusValue
                    is Document -> syllabusValue.toJson()
                    null -> null
                    else -> syllabusValue.toString()
                }

                ProjectSchema(
                    _id = it.getString("_id") ?: return null,
                    title = it.getString("title") ?: "New Project",
                    description = it.getString("description") ?: "",
                    sources = (it.get("sources") as? List<*>)?.mapNotNull { source ->
                        (source as? Document)?.let { sourceDoc ->
                            Source(
                                name = sourceDoc.getString("name") ?: "",
                                content = sourceDoc.getString("content") ?: "",
                                type = sourceDoc.getString("type") ?: "text/plain"
                            )
                        }
                    }?.toMutableList() ?: mutableListOf(),
                    syllabus = syllabusString,
                    createdAt = it.getDate("createdAt")?.toInstant() ?: Instant.now(),
                    updatedAt = it.getDate("updatedAt")?.toInstant() ?: Instant.now()
                )
            } catch (e: Exception) {
                println("Error parsing project $id: ${e.message}")
                null
            }
        }
    }

    suspend fun addSource(projectId: String, source: Source) {
        val project = getProjectById(projectId)
        if (project!=null){
            val sources = project.sources.toMutableList()
            sources.add(source)
            projectCollection.updateOne(Document().apply { append("_id", projectId) }, Document().apply { append("\$set", Document().apply { append("sources", sources) }) })
        }
    }

    suspend fun updateProjectSyllabus(projectId: String, syllabusJson: String): Boolean {
        val project = getProjectById(projectId)
        if (project != null) {
            val updateDoc = Document().apply {
                append("\$set", Document().apply {
                    append("syllabus", syllabusJson)
                    append("updatedAt", Instant.now())
                })
            }
            val result = projectCollection.updateOne(
                Document().apply { append("_id", projectId) },
                updateDoc
            )
            return result.wasAcknowledged()
        }
        return false
    }

    suspend fun getSyllabus(projectId: String): String {
        val project = getProjectById(projectId)
        if (project != null) {
            println(project.syllabus)
            return project.syllabus ?: ""
        } else {
            println("Project not found")
        }
        return ""
    }
}