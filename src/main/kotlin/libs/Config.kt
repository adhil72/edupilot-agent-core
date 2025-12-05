package com.edupilot.libs

import com.google.gson.Gson

class Config {
    val mongodbUri:String
    val dbName: String

    init {
        val configString = javaClass.getResource("/config.json")!!.readText()
        val config = Gson().fromJson(configString, Map::class.java)
        mongodbUri = config["mongoUrl"] as String
        dbName = config["mongoDbName"] as String
    }
}