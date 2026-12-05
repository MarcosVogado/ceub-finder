package com.example.ceubfinder.activities

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ceubfinder.ai.ObjectAnalysisResult
import com.example.ceubfinder.data.database.CeubDatabaseHelper
import com.example.ceubfinder.ui.theme.CEUBFinderTheme
import java.io.File

class CadastroActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OBJETO_ID = "extra_objeto_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val dbHelper = CeubDatabaseHelper(this)
        val objetoIdToEdit = intent.getLongExtra(EXTRA_OBJETO_ID, -1L).takeIf { it != -1L }

        val aiResultState = mutableStateOf<ObjectAnalysisResult?>(null)
        val suggestedFotoPathState = mutableStateOf<String?>(null)

        val scannerLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val fotoPath = result.data?.getStringExtra(ScannerActivity.EXTRA_FOTO_PATH)
                @Suppress("DEPRECATION")
                val aiResult = result.data?.getSerializableExtra(ScannerActivity.EXTRA_AI_RESULT) as? ObjectAnalysisResult
                aiResultState.value = aiResult
                suggestedFotoPathState.value = fotoPath
            }
        }

        setContent {
            CEUBFinderTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val aiResult by aiResultState
                    val suggestedFotoPath by suggestedFotoPathState

                    CadastroActivityScreen(
                        dbHelper = dbHelper,
                        objetoIdToEdit = objetoIdToEdit,
                        aiSuggestion = aiResult,
                        suggestedFotoPath = suggestedFotoPath,
                        onLaunchScanner = {
                            scannerLauncher.launch(Intent(this, ScannerActivity::class.java))
                        },
                        onSaveFinished = {
                            setResult(Activity.RESULT_OK)
                            finish()
                        },
                        onBack = { finish() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CadastroActivityScreen(
    dbHelper: CeubDatabaseHelper,
    objetoIdToEdit: Long?,
    aiSuggestion: ObjectAnalysisResult?,
    suggestedFotoPath: String?,
    onLaunchScanner: () -> Unit,
    onSaveFinished: () -> Unit,
    onBack: () -> Unit
) {
    val categorias = remember { dbHelper.getAllCategorias() }

    var nome by remember { mutableStateOf("") }
    var selectedCategoriaId by remember { mutableStateOf(categorias.firstOrNull()?.id ?: 1L) }
    var descricao by remember { mutableStateOf("") }
    var localEspecifico by remember { mutableStateOf("") }
    var pontoReferencia by remember { mutableStateOf("") }
    var detalhesLocal by remember { mutableStateOf("") }
    var dataEncontrado by remember { mutableStateOf("") }
    var fotoPath by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var aiSuggestedFields by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(objetoIdToEdit) {
        if (objetoIdToEdit != null) {
            dbHelper.getObjetoById(objetoIdToEdit)?.let { obj ->
                nome = obj.nome
                selectedCategoriaId = obj.categoriaId
                descricao = obj.descricao ?: ""
                localEspecifico = obj.localEspecifico
                pontoReferencia = obj.pontoReferencia ?: ""
                detalhesLocal = obj.detalhesLocal ?: ""
                dataEncontrado = obj.dataEncontrado
                fotoPath = obj.fotoPath
            }
        }
    }

    LaunchedEffect(aiSuggestion) {
        aiSuggestion ?: return@LaunchedEffect
        val newFields = mutableSetOf<String>()
        if (aiSuggestion.nome.isNotBlank()) {
            nome = aiSuggestion.nome
            newFields.add("nome")
        }
        if (aiSuggestion.descricao.isNotBlank()) {
            descricao = buildDescription(aiSuggestion)
            newFields.add("descricao")
        }
        if (aiSuggestion.categoria.isNotBlank()) {
            val matchedCat = categorias.find { it.nome.lowercase() == aiSuggestion.categoria.lowercase() }
            if (matchedCat != null) {
                selectedCategoriaId = matchedCat.id
                newFields.add("categoria")
            }
        }
        aiSuggestedFields = newFields
    }

    LaunchedEffect(suggestedFotoPath) {
        suggestedFotoPath?.let { fotoPath = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (objetoIdToEdit == null) "Cadastrar Objeto" else "Editar Objeto") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Voltar") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (aiSuggestedFields.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Campos marcados com [IA] foram sugeridos automaticamente. Revise e confirme antes de salvar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(140.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!fotoPath.isNullOrBlank()) {
                            AsyncImage(
                                model = File(fotoPath!!),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.outline)
                        }
                    }

                    if (objetoIdToEdit == null) {
                        Button(
                            onClick = onLaunchScanner,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (fotoPath == null) "Fotografar e Analisar com IA" else "Refazer Análise com IA")
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text(if ("nome" in aiSuggestedFields) "Nome do objeto * [IA]" else "Nome do objeto *") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = if ("nome" in aiSuggestedFields) OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        focusedBorderColor = MaterialTheme.colorScheme.tertiary
                    ) else OutlinedTextFieldDefaults.colors()
                )
            }

            item {
                Text(
                    text = if ("categoria" in aiSuggestedFields) "Categoria * [IA]" else "Categoria *",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if ("categoria" in aiSuggestedFields) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categorias) { cat ->
                        FilterChip(
                            selected = selectedCategoriaId == cat.id,
                            onClick = { selectedCategoriaId = cat.id },
                            label = { Text(cat.nome) }
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = localEspecifico,
                    onValueChange = { localEspecifico = it },
                    label = { Text("Local específico * (ex: Biblioteca, Bloco A)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }

            item {
                OutlinedTextField(
                    value = pontoReferencia,
                    onValueChange = { pontoReferencia = it },
                    label = { Text("Ponto de referência (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }

            item {
                OutlinedTextField(
                    value = detalhesLocal,
                    onValueChange = { detalhesLocal = it },
                    label = { Text("Detalhes do local (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 2
                )
            }

            item {
                OutlinedTextField(
                    value = dataEncontrado,
                    onValueChange = { dataEncontrado = it },
                    label = { Text("Data encontrado * (ex: 2026-05-15)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }

            item {
                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = { Text(if ("descricao" in aiSuggestedFields) "Descrição [IA]" else "Descrição (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 4,
                    colors = if ("descricao" in aiSuggestedFields) OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        focusedBorderColor = MaterialTheme.colorScheme.tertiary
                    ) else OutlinedTextFieldDefaults.colors()
                )
            }

            if (errorMessage != null) {
                item {
                    Text(text = errorMessage!!, color = MaterialTheme.colorScheme.error)
                }
            }

            item {
                Button(
                    onClick = {
                        val dateValid = dataEncontrado.isNotBlank() && dataEncontrado.length >= 8
                        when {
                            nome.isBlank() || localEspecifico.isBlank() || dataEncontrado.isBlank() ->
                                errorMessage = "Preencha todos os campos obrigatórios (*)."
                            !dateValid ->
                                errorMessage = "Informe uma data válida (ex: 2026-05-15)."
                            else -> {
                                if (objetoIdToEdit == null) {
                                    dbHelper.insertObjeto(
                                        categoriaId = selectedCategoriaId,
                                        nome = nome,
                                        descricao = descricao.ifBlank { null },
                                        localEspecifico = localEspecifico,
                                        pontoReferencia = pontoReferencia.ifBlank { null },
                                        detalhesLocal = detalhesLocal.ifBlank { null },
                                        dataEncontrado = dataEncontrado,
                                        fotoPath = fotoPath
                                    )
                                } else {
                                    dbHelper.updateObjeto(
                                        id = objetoIdToEdit,
                                        categoriaId = selectedCategoriaId,
                                        nome = nome,
                                        descricao = descricao.ifBlank { null },
                                        localEspecifico = localEspecifico,
                                        pontoReferencia = pontoReferencia.ifBlank { null },
                                        detalhesLocal = detalhesLocal.ifBlank { null },
                                        dataEncontrado = dataEncontrado,
                                        fotoPath = fotoPath
                                    )
                                }
                                onSaveFinished()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Salvar Registro")
                }
            }
        }
    }
}

private fun buildDescription(result: ObjectAnalysisResult): String {
    val parts = mutableListOf<String>()
    if (result.descricao.isNotBlank()) parts.add(result.descricao)
    if (result.cor.isNotBlank()) parts.add("Cor: ${result.cor}")
    if (result.material.isNotBlank()) parts.add("Material: ${result.material}")
    if (result.marca.isNotBlank()) parts.add("Texto visível: ${result.marca}")
    if (result.caracteristicasVisuais.isNotEmpty()) {
        parts.add("Características: ${result.caracteristicasVisuais.joinToString(", ")}")
    }
    return if (parts.isEmpty()) "" else parts.joinToString(". ").trimEnd('.') + "."
}
