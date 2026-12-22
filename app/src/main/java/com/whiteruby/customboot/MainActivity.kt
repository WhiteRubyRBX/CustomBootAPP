package com.whiteruby.customboot
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val Ink = Color(0xFF17191D)
private val Muted = Color(0xFF777D87)
private val CanvasColor = Color(0xFFF5F6F8)
private val Accent = Color(0xFF5865F2)

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  setContent {
   MaterialTheme(colorScheme = lightColorScheme(primary = Accent, onPrimary = Color.White, background = CanvasColor, surface = Color.White, onSurface = Ink)) {
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf<String?>(null) }
    var mediaInfo by remember { mutableStateOf<MediaInfo?>(null) }
    var status by remember { mutableStateOf("Importe um vídeo ou GIF para começar.") }
    var busy by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf<File?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
     if (uri != null) {
      selectedUri = uri
      runCatching { contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
      fileName = queryDisplayName(uri); busy = true; status = "Analisando mídia…"
      lifecycleScope.launch {
       try { mediaInfo = withContext(Dispatchers.IO) { MediaAnalyzer.analyze(this@MainActivity, uri) }; status = "Mídia analisada. Pronta para conversão." }
       catch (e: Exception) { mediaInfo = null; status = e.message ?: "Não foi possível analisar o arquivo." }
       finally { busy = false }
      }
     }
    }
    Scaffold(containerColor = CanvasColor, bottomBar = {
     NavigationBar(containerColor = Color.White) {
      NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Rounded.Animation, null) }, label = { Text("Criar") })
      NavigationBarItem(selected = false, onClick = {}, icon = { Icon(Icons.Rounded.Collections, null) }, label = { Text("Projetos") })
      NavigationBarItem(selected = false, onClick = {}, icon = { Icon(Icons.Rounded.Settings, null) }, label = { Text("Ajustes") })
     }
    }) { padding ->
     LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
      item { Row(verticalAlignment = Alignment.CenterVertically) {
       Column(Modifier.weight(1f)) {
        Text("CUSTOM BOOT", style = MaterialTheme.typography.labelMedium, color = Accent, fontWeight = FontWeight.Bold)
        Text("Sua inicialização.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Ink)
       }
       Box(Modifier.size(44.dp).background(Color(0xFFE8EAFE), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Animation, null, tint = Accent) }
      } }
      item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
       Text("Crie uma boot animation", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
       Text("Transforme um vídeo ou GIF em uma animação de inicialização .mrc.", color = Muted, style = MaterialTheme.typography.bodyMedium)
      } }
      item { Surface(shape = RoundedCornerShape(24.dp), color = Color.White, tonalElevation = 1.dp) {
       Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.VideoLibrary, null, tint = Accent); Spacer(Modifier.width(10.dp)); Text("Arquivo de origem", fontWeight = FontWeight.SemiBold) }
        if (fileName == null) {
         Box(Modifier.fillMaxWidth().height(145.dp).background(Color(0xFFF5F6FA), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
           Icon(Icons.Rounded.Add, null, tint = Accent, modifier = Modifier.size(32.dp))
           Text("Selecione um vídeo ou GIF", fontWeight = FontWeight.SemiBold)
           Text("MP4, GIF e outros formatos compatíveis", color = Muted, style = MaterialTheme.typography.bodySmall)
          }
         }
        } else {
         Text(fileName!!, fontWeight = FontWeight.SemiBold)
         mediaInfo?.let { info ->
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
           Metric("Duração", "%.2f s".format(info.durationMs / 1000.0))
           Metric("FPS", "%.2f → %d".format(info.sourceFps, info.outputFps))
           Metric("Resolução", "${info.width} × ${info.height}")
          }
          Text("${info.frameCount} quadros · ${info.folderCount} pastas partN", color = Muted, style = MaterialTheme.typography.bodySmall)
         }
        }
        Button(onClick = { picker.launch(arrayOf("video/*", "image/gif")) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
         Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text(if (fileName == null) "Escolher arquivo" else "Trocar arquivo")
        }
       }
      } }
      item { Surface(shape = RoundedCornerShape(24.dp), color = Color.White) {
       Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Text("Configuração automática", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        InfoLine("FPS de saída", "Original até 30 FPS; acima disso, limitado a 30.")
        InfoLine("Organização", "Até 52 imagens em cada pasta partN.")
        InfoLine("Qualidade", "PNG reprocessado sem perdas visuais.")
        InfoLine("Estrutura", "ZIP .mrc com desc.txt e pastas sequenciais.")
       }
      } }
      item { Button(enabled = selectedUri != null && mediaInfo != null && !busy, onClick = {
       val uri = selectedUri ?: return@Button
       val info = mediaInfo ?: return@Button
       busy = true; status = "Gerando quadros e montando o .mrc…"
       lifecycleScope.launch {
        try { output = withContext(Dispatchers.IO) { MrcGenerator.generate(this@MainActivity, uri, cacheDir, info) }; status = "Arquivo criado e validado: ${output!!.name}" }
        catch (e: Exception) { status = e.message ?: "Falha ao gerar o arquivo." }
        finally { busy = false }
       }
      }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) {
       if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp) else Text("Gerar arquivo .MRC", fontWeight = FontWeight.Bold)
      } }
      item { Surface(color = Color(0xFFEDEFFE), shape = RoundedCornerShape(16.dp)) {
       Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (output != null) "Pronto para exportar" else "Status", color = Accent, fontWeight = FontWeight.Bold)
        Text(status, color = Ink, style = MaterialTheme.typography.bodyMedium)
        output?.let { file -> TextButton(onClick = { shareFile(file) }) { Text("Compartilhar .mrc") } }
       }
      } }
      item { Text("A aplicação no Theme Manager e o acesso à pasta do sistema ainda exigem validação específica por versão. Esta versão gera o arquivo, mas não altera a animação instalada.", color = Muted, style = MaterialTheme.typography.bodySmall) }
     }
    }
   }
  }
 }
 private fun queryDisplayName(uri: Uri): String {
  contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) return it.getString(0) ?: "Mídia selecionada" }
  return uri.lastPathSegment ?: "Mídia selecionada"
 }
 private fun shareFile(file: File) {
  val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.provider", file)
  val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply { type = "application/zip"; putExtra(android.content.Intent.EXTRA_STREAM, uri); addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
  startActivity(android.content.Intent.createChooser(intent, "Exportar boot animation"))
 }
}
@Composable private fun Metric(label: String, value: String) { Column { Text(label, color = Muted, style = MaterialTheme.typography.labelSmall); Text(value, fontWeight = FontWeight.SemiBold) } }
@Composable private fun InfoLine(label: String, value: String) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(label, color = Muted, style = MaterialTheme.typography.bodySmall); Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium) } }
