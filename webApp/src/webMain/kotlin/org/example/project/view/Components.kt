package view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun SectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B)
                        )
                    }
                }
                if (headerAction != null) {
                    Spacer(Modifier.width(12.dp))
                    headerAction()
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFE2E8F0))
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun ConcordanceBadge(
    coefficientF: Double,
    thresholdF: Double,
    isConcordant: Boolean
) {
    val bgColor = if (isConcordant) Color(0xFFDCFCE7) else Color(0xFFFEF3C7)
    val textColor = if (isConcordant) Color(0xFF166534) else Color(0xFF92400E)
    val label = if (isConcordant) {
        "УЗГОДЖЕНО (F >= $thresholdF)"
    } else {
        "НЕУЗГОДЖЕНО (F < $thresholdF)"
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun MetricChip(
    label: String,
    value: String,
    accentColor: Color = Color(0xFF2563EB),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFF8FAFC),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF64748B)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}

@Composable
fun ReadOnlyDataTable(
    headers: List<Pair<String, Dp>>,
    rows: List<List<String>>,
    highlightLastRow: Boolean = false
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
    ) {
        // Заголовок таблиці
        Row(modifier = Modifier.background(Color(0xFFF1F5F9))) {
            headers.forEach { (title, width) ->
                Box(
                    modifier = Modifier
                        .width(width)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155)
                    )
                }
            }
        }
        HorizontalDivider(color = Color(0xFFCBD5E1))

        // Рядки даних
        rows.forEachIndexed { rowIdx, cells ->
            val isLast = highlightLastRow && rowIdx == rows.lastIndex
            val rowBg = when {
                isLast -> Color(0xFFEFF6FF)
                rowIdx % 2 == 1 -> Color(0xFFFAFAFA)
                else -> Color.White
            }
            Row(modifier = Modifier.background(rowBg)) {
                headers.forEachIndexed { colIdx, (_, width) ->
                    Box(
                        modifier = Modifier
                            .width(width)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = cells.getOrElse(colIdx) { "" },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isLast || colIdx == 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = Color(0xFF0F172A)
                        )
                    }
                }
            }
            if (rowIdx < rows.lastIndex) {
                HorizontalDivider(color = Color(0xFFE2E8F0))
            }
        }
    }
}