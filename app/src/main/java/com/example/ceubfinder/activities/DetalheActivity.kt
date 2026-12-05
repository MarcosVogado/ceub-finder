package com.example.ceubfinder.activities

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.ceubfinder.data.database.CeubDatabaseHelper
import com.example.ceubfinder.ui.screens.publico.DetalheObjetoScreen
import com.example.ceubfinder.ui.theme.CEUBFinderTheme

class DetalheActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OBJETO_ID = "extra_objeto_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val dbHelper = CeubDatabaseHelper(this)
        val objetoId = intent.getLongExtra(EXTRA_OBJETO_ID, 0L)

        setContent {
            CEUBFinderTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DetalheObjetoScreen(
                        dbHelper = dbHelper,
                        objetoId = objetoId,
                        onBack = { finish() }
                    )
                }
            }
        }
    }
}
