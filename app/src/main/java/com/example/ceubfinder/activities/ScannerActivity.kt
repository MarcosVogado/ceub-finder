package com.example.ceubfinder.activities

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ceubfinder.ai.ObjectAnalysisResult
import com.example.ceubfinder.ai.ObjectImageAnalyzer
import com.example.ceubfinder.ai.TextRecognitionService
import com.example.ceubfinder.camera.CameraCaptureManager
import com.example.ceubfinder.ui.theme.CEUBFinderTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ScannerActivity : ComponentActivity() {

    companion object {
        const val EXTRA_FOTO_PATH = "extra_foto_path"
        const val EXTRA_AI_RESULT = "extra_ai_result"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CEUBFinderTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ScannerScreen(
                        onResult = { fotoPath, aiResult ->
                            val intent = Intent().apply {
                                putExtra(EXTRA_FOTO_PATH, fotoPath)
                                aiResult?.let { putExtra(EXTRA_AI_RESULT, it) }
                            }
                            setResult(Activity.RESULT_OK, intent)
                            finish()
                        },
                        onCancel = {
                            setResult(Activity.RESULT_CANCELED)
                            finish()
                        }
                    )
                }
            }
        }
    }
}

private enum class ScannerUiState { IDLE, ANALYZING, RESULTS, ERROR }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScannerScreen(
    onResult: (fotoPath: String, aiResult: ObjectAnalysisResult?) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var uiState by remember { mutableStateOf(ScannerUiState.IDLE) }
    var currentPhotoFile by remember { mutableStateOf<File?>(null) }
    var aiResult by remember { mutableStateOf<ObjectAnalysisResult?>(null) }
    var errorMsg by remember { mutableStateOf("") }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && currentPhotoFile?.exists() == true) {
            uiState = ScannerUiState.ANALYZING
            scope.launch {
                try {
                    val bitmap = withContext(Dispatchers.IO) {
                        BitmapFactory.decodeFile(currentPhotoFile!!.absolutePath)
                    }
                    if (bitmap == null) {
                        errorMsg = "Não foi possível carregar a fotografia capturada."
                        uiState = ScannerUiState.ERROR
                        return@launch
                    }
                    val textService = TextRecognitionService()
                    val analyzer = ObjectImageAnalyzer()
                    val extractedText = textService.recognizeText(bitmap)
                    var result = analyzer.analyze(bitmap)
                    if (!extractedText.isNullOrBlank() && result.marca.isBlank()) {
                        result = result.copy(marca = extractedText.take(60).trim())
                    }
                    aiResult = result
                    uiState = ScannerUiState.RESULTS
                } catch (e: Exception) {
                    errorMsg = "Falha na análise. Você pode continuar o cadastro manualmente."
                    uiState = ScannerUiState.ERROR
                }
            }
        } else {
            onCancel()
        }
    }

    LaunchedEffect(Unit) {
        val pair = CameraCaptureManager.createImageFileAndUri(context)
        if (pair == null) {
            errorMsg = "Não foi possível criar arquivo para a fotografia."
            uiState = ScannerUiState.ERROR
            return@LaunchedEffect
        }
        currentPhotoFile = pair.first
        takePictureLauncher.launch(pair.second)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Análise Visual por IA") },
                navigationIcon = {
                    TextButton(onClick = onCancel) { Text("Cancelar") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (uiState) {
                ScannerUiState.IDLE -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                ScannerUiState.ANALYZING -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        currentPhotoFile?.let { file ->
                            AsyncImage(
                                model = file,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Analisando objeto...", style = MaterialTheme.typography.bodyLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "O processamento ocorre localmente no dispositivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                ScannerUiState.RESULTS -> {
                    val result = aiResult
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            currentPhotoFile?.let { file ->
                                AsyncImage(
                                    model = file,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Sugestões geradas por análise visual on-device. Revise antes de salvar.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }

                        if (result != null) {
                            item {
                                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Sugestões detectadas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (result.nome.isNotBlank()) SuggestionRow("Nome", result.nome)
                                        if (result.categoria.isNotBlank()) SuggestionRow("Categoria", result.categoria)
                                        if (result.descricao.isNotBlank()) SuggestionRow("Descrição", result.descricao)
                                        if (result.cor.isNotBlank()) SuggestionRow("Cor", result.cor)
                                        if (result.marca.isNotBlank()) SuggestionRow("Texto visível", result.marca)
                                        if (result.caracteristicasVisuais.isNotEmpty()) {
                                            SuggestionRow("Características", result.caracteristicasVisuais.joinToString(", "))
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        currentPhotoFile?.absolutePath?.let { path -> onResult(path, result) }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Usar estas sugestões no formulário")
                                }

                                OutlinedButton(
                                    onClick = {
                                        currentPhotoFile?.absolutePath?.let { path -> onResult(path, null) }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Continuar sem sugestões de IA")
                                }

                                TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                                    Text("Cancelar")
                                }
                            }
                        }
                    }
                }

                ScannerUiState.ERROR -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        currentPhotoFile?.takeIf { it.exists() }?.let { file ->
                            AsyncImage(
                                model = file,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(errorMsg, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        currentPhotoFile?.takeIf { it.exists() }?.let { file ->
                            Button(
                                onClick = { onResult(file.absolutePath, null) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Continuar com a foto (sem IA)")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        OutlinedButton(
                            onClick = onCancel,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancelar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.width(100.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}
