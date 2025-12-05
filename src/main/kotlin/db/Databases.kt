package com.edupilot.db

import com.edupilot.libs.Config
import com.mongodb.kotlin.client.coroutine.MongoClient
import com.mongodb.kotlin.client.coroutine.MongoDatabase

class DbConfig{
    companion object{
        var db: MongoDatabase? = null
    }
}

fun connectToMongoDB(): MongoDatabase {
    val uri = Config().mongodbUri
    val databaseName = Config().dbName
    if (uri.isBlank()) throw Exception("Database URL cannot be blank!")
    val mongoClient = MongoClient.create(uri)
    val database = mongoClient.getDatabase(databaseName)
    DbConfig.db = database
    return database
}
