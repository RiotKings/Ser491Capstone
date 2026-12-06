package com.example.robotcapstone.navigation

import android.content.Context

data class TourStop(
    val name: String,
    val paragraphs: List<String>
)

private data class StopDef(val name: String, val file: String)

// Reorder to match your actual walking route
private val stopDefs = listOf(
    StopDef("School of Computing & Engineering", "stop_01_intro.txt"),
    StopDef("Collaborative Classroom (CCE-030)", "stop_02_cce030.txt"),
    StopDef("Makerspace (CCE-043)", "stop_03_cce043.txt"),
    StopDef("Fabrication Space (CCE-049)", "stop_04_cce049.txt"),
    StopDef("Machine Shop (CCE-056)", "stop_05_cce056.txt"),
    StopDef("Fluids Lab (CCE-055)", "stop_06_cce055.txt"),
    StopDef("Circuits & Controls Lab (CCE-037)", "stop_07_cce037.txt"),
    StopDef("Engineering Classroom (CCE-057)", "stop_08_cce057.txt"),
    StopDef("Performance Optimization Lab (CCE-036)", "stop_09_cce036.txt"),
    StopDef("Structures Lab (CCE-039)", "stop_10_cce039a.txt"),
    StopDef("Geotechnical Lab (CCE-039)", "stop_11_cce039b.txt"),
    StopDef("Environmental Lab (CCE-053)", "stop_12_cce053.txt"),
)

fun loadTourStops(context: Context): List<TourStop> =
    stopDefs.map { def ->
        val text = try {
            context.assets.open("scripts/${def.file}")
                .bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            // Missing file: speak a placeholder instead of crashing
            "Script file ${def.file} is missing."
        }
        TourStop(
            name = def.name,
            paragraphs = text
                .replace(Regex("[\\u00A0\\u202F\\u2007\\u2009\\u200B]"), " ")
                .split(Regex("\\n\\s*\\n"))
                .map { it.trim().replace(Regex("\\s+"), " ") }
                .filter { it.isNotEmpty() }
        )
    }