package com.example.ceubfinder.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.ceubfinder.data.database.CeubDatabaseHelper
import com.example.ceubfinder.ui.screens.publico.BuscarScreen
import com.example.ceubfinder.ui.theme.CEUBFinderTheme

class ListagemActivity : ComponentActivity() {

    companion object {
        const val EXTRA_QUERY = "extra_query"
        const val EXTRA_CATEGORY_ID = "extra_category_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val dbHelper = CeubDatabaseHelper(this)
        val initialQuery = intent.getStringExtra(EXTRA_QUERY)
        val initialCategoryId = intent.getLongExtra(EXTRA_CATEGORY_ID, -1L).takeIf { it > 0L }

        setContent {
            CEUBFinderTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BuscarScreen(
                        dbHelper = dbHelper,
                        initialQuery = initialQuery,
                        initialCategoryId = initialCategoryId,
                        onNavigateToDetail = { objetoId ->
                            startActivity(
                                Intent(this, DetalheActivity::class.java).apply {
                                    putExtra(DetalheActivity.EXTRA_OBJETO_ID, objetoId)
                                }
                            )
                        },
                        onBack = { finish() }
                    )
                }
            }
        }
    }
}
