package dev.ikayz.budgetnest

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.ikayz.budgetnest.ui.navigation.BudgetNestApp
import dev.ikayz.budgetnest.ui.theme.BudgetNestTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as BudgetNestApplication).container

        setContent {
            BudgetNestTheme {
                BudgetNestApp(appContainer = appContainer)
            }
        }
    }
}
