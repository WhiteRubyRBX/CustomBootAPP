package com.whiteruby.customboot.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.whiteruby.customboot.MediaInfo

internal enum class Tab(val title: String) {
    HOME("Início"),
    CREATE("Criar"),
    PROJECTS("Projetos"),
    SETTINGS("Ajustes")
}

internal enum class Step {
    EMPTY, ANALYZING, READY, GENERATING, DONE, ERROR
}

internal enum class ExampleCategory(val title: String) {
    FURRY("Furry"),
    CLASSIC("Clássico"),
    STANDARD("Padrão")
}


internal class ExamplePost(
    val id: Int,
    val title: String,
    val videoRes: Int,
    val fileName: String,
    val order: Int,
    val category: ExampleCategory = ExampleCategory.FURRY
) {
    var saved by mutableStateOf(false)
    var mediaInfo by mutableStateOf<MediaInfo?>(null)
    var mediaInfoError by mutableStateOf(false)
}
