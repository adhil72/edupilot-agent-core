package com.edupilot

import com.edupilot.libs.Search

fun main() {
    val images = Search().searchImages("8086 Microprocessor Architecture Diagram")
    images.items?.forEach {
        println("${it.component1()} : ${it.link}")
    }
}
