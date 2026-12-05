package com.example.ceubfinder

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ceubfinder.activities.CadastroActivity
import com.example.ceubfinder.activities.DetalheActivity
import com.example.ceubfinder.activities.ListagemActivity
import com.example.ceubfinder.data.database.CeubDatabaseHelper
import com.example.ceubfinder.ui.screens.admin.*
import com.example.ceubfinder.ui.screens.publico.*
import com.example.ceubfinder.ui.theme.CEUBFinderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CEUBFinderTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CeubFinderAppNavHost()
                }
            }
        }
    }
}

@Composable
fun CeubFinderAppNavHost() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val dbHelper = remember { CeubDatabaseHelper(context) }

    NavHost(
        navController = navController,
        startDestination = "inicio"
    ) {
        composable("inicio") {
            IncioScreen(
                dbHelper = dbHelper,
                onNavigateToSearch = { query, categoryId ->
                    val intent = Intent(context, ListagemActivity::class.java).apply {
                        query?.let { putExtra(ListagemActivity.EXTRA_QUERY, it) }
                        categoryId?.let { putExtra(ListagemActivity.EXTRA_CATEGORY_ID, it) }
                    }
                    context.startActivity(intent)
                },
                onNavigateToDetail = { objetoId ->
                    context.startActivity(
                        Intent(context, DetalheActivity::class.java).apply {
                            putExtra(DetalheActivity.EXTRA_OBJETO_ID, objetoId)
                        }
                    )
                },
                onNavigateToInfo = {
                    navController.navigate("informacoes")
                },
                onNavigateToLogin = {
                    navController.navigate("login_adm")
                }
            )
        }

        composable("informacoes") {
            InformacoesScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable("login_adm") {
            LoginAdmScreen(
                onLoginSuccess = {
                    navController.navigate("dashboard_adm") {
                        popUpTo("inicio")
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable("dashboard_adm") {
            DashboardAdmScreen(
                dbHelper = dbHelper,
                onNavigateToCadastro = {
                    context.startActivity(Intent(context, CadastroActivity::class.java))
                },
                onNavigateToGerenciamento = {
                    navController.navigate("gerenciamento_adm")
                },
                onNavigateToHistorico = {
                    navController.navigate("historico_adm")
                },
                onLogout = {
                    navController.navigate("inicio") {
                        popUpTo("inicio") { inclusive = true }
                    }
                }
            )
        }

        composable("gerenciamento_adm") {
            GerenciamentoScreen(
                dbHelper = dbHelper,
                onNavigateToEdit = { objetoId ->
                    context.startActivity(
                        Intent(context, CadastroActivity::class.java).apply {
                            putExtra(CadastroActivity.EXTRA_OBJETO_ID, objetoId)
                        }
                    )
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable("historico_adm") {
            HistoricoScreen(
                dbHelper = dbHelper,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
