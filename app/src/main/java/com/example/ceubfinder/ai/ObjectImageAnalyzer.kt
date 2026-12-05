package com.example.ceubfinder.ai

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class ObjectImageAnalyzer {

    suspend fun analyze(bitmap: Bitmap): ObjectAnalysisResult {
        return suspendCancellableCoroutine { cont ->
            val image = InputImage.fromBitmap(bitmap, 0)
            val labeler = ImageLabeling.getClient(
                ImageLabelerOptions.Builder()
                    .setConfidenceThreshold(0.55f)
                    .build()
            )
            labeler.process(image)
                .addOnSuccessListener { labels ->
                    cont.resume(buildResult(labels.map { it.text to it.confidence }))
                }
                .addOnFailureListener {
                    cont.resume(ObjectAnalysisResult())
                }
        }
    }

    private fun buildResult(labels: List<Pair<String, Float>>): ObjectAnalysisResult {
        if (labels.isEmpty()) return ObjectAnalysisResult()

        val category = labels.firstNotNullOfOrNull { (l, _) -> LABEL_TO_CATEGORY[l] } ?: "Outros"
        val topPt = PT_TRANSLATIONS[labels.first().first] ?: labels.first().first
        val descParts = labels.take(3).map { (l, _) -> (PT_TRANSLATIONS[l] ?: l).lowercase() }
        val descricao = "Objeto identificado: ${descParts.joinToString(", ")}."
        val features = labels.drop(1).take(4).map { (l, _) -> PT_TRANSLATIONS[l] ?: l }

        return ObjectAnalysisResult(
            nome = topPt,
            descricao = descricao,
            categoria = category,
            caracteristicasVisuais = features
        )
    }

    companion object {
        private val LABEL_TO_CATEGORY = mapOf(
            "Electronics" to "Eletrônicos", "Mobile phone" to "Eletrônicos",
            "Earphone" to "Eletrônicos", "Headphones" to "Eletrônicos",
            "Laptop" to "Eletrônicos", "Tablet computer" to "Eletrônicos",
            "Camera" to "Eletrônicos", "Gadget" to "Eletrônicos",
            "Technology" to "Eletrônicos", "Audio equipment" to "Eletrônicos",
            "Wallet" to "Carteiras e acessórios", "Handbag" to "Carteiras e acessórios",
            "Bag" to "Carteiras e acessórios", "Glasses" to "Carteiras e acessórios",
            "Watch" to "Carteiras e acessórios", "Sunglasses" to "Carteiras e acessórios",
            "Necklace" to "Carteiras e acessórios", "Bracelet" to "Carteiras e acessórios",
            "Ring" to "Carteiras e acessórios", "Jewellery" to "Carteiras e acessórios",
            "Accessory" to "Carteiras e acessórios",
            "Key" to "Chaves", "Keys" to "Chaves",
            "Book" to "Materiais acadêmicos", "Notebook" to "Materiais acadêmicos",
            "Pen" to "Materiais acadêmicos", "Pencil" to "Materiais acadêmicos",
            "Stationery" to "Materiais acadêmicos", "Backpack" to "Materiais acadêmicos",
            "Office supplies" to "Materiais acadêmicos",
            "Jacket" to "Vestuário", "Clothing" to "Vestuário", "T-shirt" to "Vestuário",
            "Shirt" to "Vestuário", "Cap" to "Vestuário", "Hat" to "Vestuário",
            "Shoe" to "Vestuário", "Footwear" to "Vestuário", "Umbrella" to "Vestuário",
            "Bottle" to "Garrafas", "Water bottle" to "Garrafas", "Drinkware" to "Garrafas"
        )

        private val PT_TRANSLATIONS = mapOf(
            "Electronics" to "Eletrônico", "Mobile phone" to "Celular",
            "Earphone" to "Fone de ouvido", "Headphones" to "Fones de ouvido",
            "Laptop" to "Notebook", "Tablet computer" to "Tablet",
            "Camera" to "Câmera", "Gadget" to "Dispositivo eletrônico",
            "Audio equipment" to "Equipamento de áudio",
            "Wallet" to "Carteira", "Handbag" to "Bolsa", "Bag" to "Bolsa",
            "Glasses" to "Óculos", "Watch" to "Relógio", "Sunglasses" to "Óculos de sol",
            "Necklace" to "Colar", "Bracelet" to "Pulseira", "Ring" to "Anel",
            "Jewellery" to "Joia", "Accessory" to "Acessório",
            "Key" to "Chave", "Keys" to "Chaves",
            "Book" to "Livro", "Notebook" to "Caderno", "Pen" to "Caneta",
            "Pencil" to "Lápis", "Stationery" to "Material de escrita",
            "Backpack" to "Mochila", "Office supplies" to "Material de escritório",
            "Jacket" to "Jaqueta", "Clothing" to "Roupa", "T-shirt" to "Camiseta",
            "Shirt" to "Camisa", "Cap" to "Boné", "Hat" to "Chapéu",
            "Shoe" to "Sapato", "Footwear" to "Calçado", "Umbrella" to "Guarda-chuva",
            "Bottle" to "Garrafa", "Water bottle" to "Garrafa d'água",
            "Drinkware" to "Utensílio para bebida"
        )
    }
}
