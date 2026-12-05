package com.example.ceubfinder.ai

import java.io.Serializable

data class ObjectAnalysisResult(
    val nome: String = "",
    val descricao: String = "",
    val categoria: String = "",
    val cor: String = "",
    val material: String = "",
    val marca: String = "",
    val modelo: String = "",
    val caracteristicasVisuais: List<String> = emptyList()
) : Serializable
