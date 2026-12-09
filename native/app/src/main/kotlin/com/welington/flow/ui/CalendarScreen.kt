package com.welington.flow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.welington.flow.data.FlowRepository
import com.welington.flow.ui.theme.Gold
import com.welington.flow.ui.theme.HpRed
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private val MONTH_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("pt", "BR"))

@Composable
fun CalendarScreen(repo: FlowRepository, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var month by remember { mutableStateOf(YearMonth.now(FLOW_ZONE)) }
    var selected by remember { mutableStateOf(LocalDate.now(FLOW_ZONE)) }
    var showAdd by remember { mutableStateOf(false) }

    val fromKey = month.atDay(1).toString()
    val toKey = month.atEndOfMonth().toString()
    val monthEvents by repo.events.eventsForRangeFlow(fromKey, toKey)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val daysWithEvents = remember(monthEvents) {
        monthEvents.map { it.dateKey }.toSet()
    }
    val selectedEvents = remember(monthEvents, selected) {
        monthEvents.filter { it.dateKey == selected.toString() }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            FlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { month = month.minusMonths(1) }) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Mês anterior")
                    }
                    Text(
                        text = month.format(MONTH_FORMAT)
                            .replaceFirstChar { it.uppercaseChar() },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { month = month.plusMonths(1) }) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Próximo mês")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (label in listOf("S", "T", "Q", "Q", "S", "S", "D")) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                // Grade do mês, começando na segunda-feira.
                val firstDay = month.atDay(1)
                val offset = firstDay.dayOfWeek.value - 1 // segunda = 0
                val totalCells = offset + month.lengthOfMonth()
                val weeks = (totalCells + 6) / 7
                for (week in 0 until weeks) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val cell = week * 7 + col
                            val day = cell - offset + 1
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day in 1..month.lengthOfMonth()) {
                                    val date = month.atDay(day)
                                    val isSelected = date == selected
                                    val isToday = date == LocalDate.now(FLOW_ZONE)
                                    val hasEvents = daysWithEvents.contains(date.toString())
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> Gold.copy(alpha = 0.25f)
                                                    isToday -> MaterialTheme.colorScheme.surfaceVariant
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            )
                                            .clickable {
                                                selected = date
                                                showAdd = false
                                            }
                                            .padding(vertical = 8.dp)
                                            .fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = day.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (hasEvents) Gold else MaterialTheme.colorScheme.surface)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            FlowCard {
                Text(
                    text = formatDateLong(selected),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (selectedEvents.isEmpty()) {
                    Text(text = "Nenhuma missão neste dia.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    for (event in selectedEvents) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                                color = if (event.status == "concluido" || event.status == "cancelado") {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = "${formatTime(event.startMillis)} – ${formatTime(event.endMillis)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (showAdd) {
                    var title by remember(selected) { mutableStateOf("") }
                    var start by remember(selected) { mutableStateOf("") }
                    var end by remember(selected) { mutableStateOf("") }
                    var error by remember(selected) { mutableStateOf<String?>(null) }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Título") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = start,
                            onValueChange = { start = it },
                            label = { Text("Início (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = end,
                            onValueChange = { end = it },
                            label = { Text("Fim (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    error?.let {
                        Text(text = it, color = HpRed, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val startTime = parseTimeOrNull(start)
                                val endTime = parseTimeOrNull(end)
                                if (title.isBlank() || startTime == null || endTime == null) {
                                    error = "Preencha o título e os horários (HH:mm)."
                                    return@Button
                                }
                                if (!endTime.isAfter(startTime)) {
                                    error = "O fim precisa ser depois do início."
                                    return@Button
                                }
                                val startMillis = selected.atTime(startTime).atZone(FLOW_ZONE).toInstant().toEpochMilli()
                                val endMillis = selected.atTime(endTime).atZone(FLOW_ZONE).toInstant().toEpochMilli()
                                scope.launch {
                                    repo.events.addEvent(title.trim(), startMillis, endMillis, selected.toString(), "Acampamento")
                                    showAdd = false
                                }
                            }
                        ) {
                            Text("Criar")
                        }
                        OutlinedButton(onClick = { showAdd = false }) { Text("Cancelar") }
                    }
                } else {
                    OutlinedButton(
                        onClick = { showAdd = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(text = "Adicionar missão neste dia")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun parseTimeOrNull(text: String): LocalTime? = try {
    LocalTime.parse(text.trim())
} catch (_: Exception) {
    null
}
