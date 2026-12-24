package com.whiteruby.customboot

import com.whiteruby.customboot.model.Step

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class MediaWorkflowViewModel : ViewModel() {
    var step by mutableStateOf(Step.EMPTY)
        private set
    var selectedUri by mutableStateOf<Uri?>(null)
        private set
    var selectedFileName by mutableStateOf<String?>(null)
        private set
    var mediaInfo by mutableStateOf<MediaInfo?>(null)
        private set
    var mediaError by mutableStateOf<String?>(null)
        private set
    var generatedFile by mutableStateOf<File?>(null)
        private set
    var completedFrames by mutableIntStateOf(0)
        private set
    var totalFrames by mutableIntStateOf(0)
        private set
    var generationStage by mutableStateOf("Aguardando início")
        private set
    val progress: Float
        get() = if (totalFrames == 0) 0f else completedFrames.toFloat() / totalFrames

    private var operation: Job? = null

    fun selectMedia(context: Context, uri: Uri, fileName: String) {
        operation?.cancel()
        selectedUri = uri
        selectedFileName = fileName
        mediaInfo = null
        mediaError = null
        generatedFile = null
        completedFrames = 0
        totalFrames = 0
        step = Step.ANALYZING
        operation = viewModelScope.launch {
            try {
                val info = withContext(Dispatchers.IO) { MediaAnalyzer.analyze(context, uri) }
                if (selectedUri == uri) {
                    mediaInfo = info
                    step = Step.READY
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (selectedUri == uri) {
                    mediaError = error.message ?: "Não foi possível analisar esta mídia."
                    step = Step.ERROR
                }
            }
        }
    }

    fun generate(context: Context, onMessage: (String) -> Unit) {
        val uri = selectedUri ?: return
        val info = mediaInfo ?: return
        if (step != Step.READY) return
        operation?.cancel()
        completedFrames = 0
        totalFrames = info.frameCount
        generationStage = "Iniciando conversão"
        mediaError = null
        step = Step.GENERATING
        operation = viewModelScope.launch {
            try {
                val lastPublishedFrame = AtomicInteger(0)
                val file = withContext(Dispatchers.IO) {
                    val outputDirectory = File(context.filesDir, "generated").apply { mkdirs() }
                    MrcGenerator.generate(
                        context, uri, context.cacheDir, outputDirectory, info,
                        onProgress = { completed, total ->
                            // FFmpegKit calls from a native worker thread. Publish at most
                            // every four frames to avoid flooding the main dispatcher.
                            val previous = lastPublishedFrame.get()
                            if (completed == total || completed - previous >= 4) {
                                if (lastPublishedFrame.compareAndSet(previous, completed)) {
                                    viewModelScope.launch(Dispatchers.Main.immediate) {
                                        if (step == Step.GENERATING) {
                                            completedFrames = completed
                                            totalFrames = total
                                        }
                                    }
                                }
                            }
                        },
                        onStage = { stage ->
                            viewModelScope.launch(Dispatchers.Main.immediate) {
                                if (step == Step.GENERATING) generationStage = stage
                            }
                        }
                    )
                }
                generatedFile = file
                completedFrames = info.frameCount
                step = Step.DONE
                onMessage("Arquivo .mrc gerado e validado.")
            } catch (cancelled: CancellationException) {
                if (step == Step.GENERATING) step = Step.READY
                throw cancelled
            } catch (error: UnsatisfiedLinkError) {
                android.util.Log.e("CustomBoot", "Biblioteca nativa do FFmpeg indisponível", error)
                mediaError = "Não foi possível carregar a biblioteca nativa do FFmpeg. Reinstale o APK completo e verifique a compatibilidade ARM64."
                step = Step.ERROR
            } catch (error: Exception) {
                android.util.Log.e("CustomBoot", "Falha ao gerar o arquivo MRC", error)
                mediaError = error.message?.takeIf { it.isNotBlank() }
                    ?: "Falha ao gerar o arquivo .mrc (${error.javaClass.simpleName})."
                step = Step.ERROR
            }
        }
    }

    fun cancelGeneration() {
        if (step != Step.GENERATING) return
        operation?.cancel()
        operation = null
        completedFrames = 0
        step = Step.READY
    }

    fun reset() {
        operation?.cancel()
        operation = null
        selectedUri = null
        selectedFileName = null
        mediaInfo = null
        mediaError = null
        generatedFile = null
        completedFrames = 0
        totalFrames = 0
        generationStage = "Aguardando início"
        step = Step.EMPTY
    }

    override fun onCleared() {
        operation?.cancel()
        super.onCleared()
    }
}
