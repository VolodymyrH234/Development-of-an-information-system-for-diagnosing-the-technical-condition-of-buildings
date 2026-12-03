package view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import controller.AppController

@Composable
fun CatalogsView(controller: AppController) {
    val project = controller.project
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Вбудовані тестові набори даних
        SectionCard(
            title = "Готові набори даних (пресети)",
            subtitle = "Швидке завантаження контрольних прикладів для перевірки алгоритму"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = { controller.loadPreset(0) }) {
                    Text("Пресет 1: Узгодження (F = 0.641)")
                }
                OutlinedButton(onClick = { controller.loadPreset(1) }) {
                    Text("Пресет 2: Неузгодження — 4 ітерації (F = 0.900)")
                }
                OutlinedButton(onClick = { controller.loadPreset(2) }) {
                    Text("Пресет 3: Складська будівля — 2 ітерації")
                }
            }
        }

        // 2. Збережені проєкти у сховищі браузера (CloudStorage)
        SectionCard(
            title = "Збережені проєкти у сховищі браузера",
            subtitle = "Локальне хмарне сховище зберігає матриці експертних оцінок між сеансами",
            headerAction = {
                Button(onClick = { controller.saveToCloudStorage() }) {
                    Text("Зберегти поточний проєкт")
                }
            }
        ) {
            if (controller.savedProjects.isEmpty()) {
                Text(
                    text = "Збережених проєктів поки немає. Натисніть «Зберегти поточний проєкт».",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF64748B)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    controller.savedProjects.forEach { item ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = Color(0xFFF8FAFC),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(item.title, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "Експертів: ${item.expertsCount} | Ознак: ${item.defectsCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF64748B)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(onClick = { controller.loadFromCloudStorage(item.key) }) {
                                        Text("Відкрити")
                                    }
                                    TextButton(onClick = { controller.deleteFromCloudStorage(item.key) }) {
                                        Text("Видалити", color = Color(0xFFDC2626))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Довідник ознак пошкоджень (дефектів)
        SectionCard(
            title = "Довідник ознак пошкоджень (m = ${project.defects.size})",
            subtitle = "Редагування кодів, назв та описів дефектів будівельних конструкцій",
            headerAction = {
                FilledTonalButton(onClick = { controller.addDefect() }) {
                    Text("+ Додати ознаку")
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                project.defects.forEachIndexed { idx, defect ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = defect.code,
                            onValueChange = { controller.updateDefect(idx, it, defect.name, defect.description) },
                            label = { Text("Код") },
                            singleLine = true,
                            modifier = Modifier.width(100.dp)
                        )
                        OutlinedTextField(
                            value = defect.name,
                            onValueChange = { controller.updateDefect(idx, defect.code, it, defect.description) },
                            label = { Text("Назва ознаки пошкодження") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = defect.description,
                            onValueChange = { controller.updateDefect(idx, defect.code, defect.name, it) },
                            label = { Text("Примітка / опис") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { controller.removeDefect(idx) },
                            enabled = project.defects.size > 2
                        ) {
                            Text("Видалити", color = if (project.defects.size > 2) Color(0xFFDC2626) else Color.Gray)
                        }
                    }
                }
            }
        }

        // 4. Довідник складу експертної групи
        SectionCard(
            title = "Склад експертної комісії (h = ${project.experts.size})",
            subtitle = "Редагування учасників експертного оцінювання",
            headerAction = {
                FilledTonalButton(onClick = { controller.addExpert() }) {
                    Text("+ Додати експерта")
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                project.experts.forEachIndexed { idx, expert ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = expert.code,
                            onValueChange = { controller.updateExpert(idx, it, expert.name, expert.position) },
                            label = { Text("Код") },
                            singleLine = true,
                            modifier = Modifier.width(100.dp)
                        )
                        OutlinedTextField(
                            value = expert.name,
                            onValueChange = { controller.updateExpert(idx, expert.code, it, expert.position) },
                            label = { Text("ПІБ / Позначення експерта") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = expert.position,
                            onValueChange = { controller.updateExpert(idx, expert.code, expert.name, it) },
                            label = { Text("Посада / кваліфікація") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { controller.removeExpert(idx) },
                            enabled = project.experts.size > 2
                        ) {
                            Text("Видалити", color = if (project.experts.size > 2) Color(0xFFDC2626) else Color.Gray)
                        }
                    }
                }
            }
        }
    }
}