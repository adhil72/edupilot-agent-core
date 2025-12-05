package com.edupilot.libs.genai.models

import com.edupilot.libs.Search
import com.google.adk.tools.Annotations
import java.util.LinkedHashMap


class Tools {
    companion object{
        @JvmStatic
        @Annotations.Schema(description = "Search web for images")
        fun searchImage(
            @Annotations.Schema(name = "query", description = "Proper search query for the image") query: String
        ): LinkedHashMap<String, String> {
            val r = Search().searchImages(query)
            val linkedHashMap = LinkedHashMap<String, String>()
            var p=1
            r.items?.forEach { i->
                linkedHashMap["${p++}"] = i.link
            }
            return linkedHashMap
        }
    }
}