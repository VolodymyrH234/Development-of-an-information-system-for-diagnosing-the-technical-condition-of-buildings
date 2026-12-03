import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import controller.AppController
import controller.AppScreen
import view.CatalogsView
import view.DiagnosticsView

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(viewportContainerId = "ComposeTarget") {
        BuildingDiagnosticsApp()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildingDiagnosticsApp() {
    val controller = remember { AppController() }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF1D4ED8),
            secondary = Color(0xFF0F766E),
            background = Color(0xFFF1F5F9),
            surface = Color.White
        )
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Діагностика технічного стану будівель",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Експертне оцінювання та перевірка узгодженості (коефіцієнт Кендалла)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B)
                            )
                        }
                    },
                    actions = {
                        AppScreen.entries.forEach { screen ->
                            val isSelected = controller.currentScreen == screen
                            if (isSelected) {
                                FilledTonalButton(
                                    onClick = { controller.selectScreen(screen) },
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Text(screen.title)
                                }
                            } else {
                                TextButton(
                                    onClick = { controller.selectScreen(screen) },
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Text(screen.title)
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF1F5F9))
                    .padding(innerPadding)
            ) {
                controller.statusMessage?.let { msg ->
                    Surface(
                        color = Color(0xFFDBEAFE),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = msg,
                                color = Color(0xFF1E3A8A),
                                style = MaterialTheme.typography.bodySmall
                            )
                            TextButton(
                                onClick = { controller.clearStatus() },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Закрити")
                            }
                        }
                    }
                }

                when (controller.currentScreen) {
                    AppScreen.DIAGNOSTICS -> DiagnosticsView(controller)
                    AppScreen.CATALOGS -> CatalogsView(controller)
                }
            }
        }
    }
}