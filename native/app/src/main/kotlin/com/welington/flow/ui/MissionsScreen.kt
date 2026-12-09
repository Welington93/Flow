package com.welington.flow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.welington.flow.data.DayEvent
import com.welington.flow.data.EventTask
import com.welington.flow.data.FlowRepository
import com.welington.flow.ui.theme.HpRed
import com.welington.flow.ui.theme.Leaf
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun statusLabel(status: String): String = when (status) {
    "concluido" -> "Concluída"
    "encerrado" -> "Encerrada"
    "cancelado" -> "Cancelada"
    else -> "Ativa"
}

@Composable
fun MissionsScreen(repo: FlowRepository, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val today = todayKey()
    val events by repo.events.eventsForDateFlow(today).collectAsStateWithLifecycle(initialValue = emptyList())
    val areas by repo.areasFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val missions by repo.missions.missionsForDateFlow(today).collectAsStateWithLifecycle(initialValue = emptyList())

    // Gera as missões diárias do dia a partir das áreas (no-op se já existirem).
    LaunchedEffect(areas) {
        if (areas.isNotEmpty()) repo.missions.ensureDailyMissions(today, areas)
    }

    var showNewMission by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatDateLong(LocalDate.now(FLOW_ZONE)),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        // Missões diárias
        item {
            FlowCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Missões diárias",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val doneCount = missions.count { it.done }
                    Text(
                        text = "$doneCount/${missions.size} concluídas",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Leaf
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (missions.isEmpty()) {
                    Text(
                        text = "Nenhuma missão hoje.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    for (mission in missions) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = mission.done,
                                onCheckedChange = {
                                    scope.launch { repo.missions.toggleMission(mission) }
                                }
                            )
                            Text(
                                text = mission.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (mission.done) {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }

        // Cards das missões (eventos) do dia
        items(events, key = { it.id }) { event ->
            EventCard(repo = repo, event = event)
        }

        item {
            if (showNewMission) {
                NewMissionForm(
                    onDone = { showNewMission = false },
                    onCreate = { title, start, end ->
                        scope.launch {
                            repo.events.addEvent(title, start, end, today, "Acampamento")
                            showNewMission = false
                        }
                    }
                )
            } else {
                OutlinedButton(
                    onClick = { showNewMission = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(text = "Nova missão")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EventCard(repo: FlowRepository, event: DayEvent) {
    val scope = rememberCoroutineScope()
    val tasks by repo.events.tasksForEventFlow(event.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val finished = event.status == "concluido" || event.status == "encerrado" || event.status == "cancelado"

    FlowCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                color = if (finished) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            StatusChip(text = statusLabel(event.status))
        }
        Text(
            text = "${formatTime(event.startMillis)} – ${formatTime(event.endMillis)}",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (tasks.isEmpty()) {
            Text(text = "Sem tarefas.", style = MaterialTheme.typography.bodyMedium)
        } else {
            for (task in tasks) {
                TaskRow(
                    repo = repo,
                    task = task,
                    enabled = !finished
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        var newTaskTitle by remember { mutableStateOf("") }
        if (!finished) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newTaskTitle,
                    onValueChange = { newTaskTitle = it },
                    label = { Text("Nova tarefa") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val title = newTaskTitle.trim()
                        if (title.isNotEmpty()) {
                            scope.launch { repo.events.addTask(event.id, title) }
                            newTaskTitle = ""
                        }
                    }
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Adicionar tarefa")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { scope.launch { repo.events.playOnTime(event.id) } }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text(text = "Play")
                }
                OutlinedButton(onClick = { scope.launch { repo.events.completeEvent(event.id) } }) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Text(text = "Concluir")
                }
                OutlinedButton(onClick = { scope.launch { repo.events.closeEvent(event.id) } }) {
                    Icon(Icons.Filled.Close, contentDescription = null)
                    Text(text = "Encerrar")
                }
            }
        }
    }
}

@Composable
private fun TaskRow(repo: FlowRepository, task: EventTask, enabled: Boolean) {
    val scope = rememberCoroutineScope()
    var running by remember(task.id) { mutableStateOf(false) }
    var elapsed by remember(task.id) { mutableStateOf(task.elapsedMs) }
    // Referência sempre atual do tempo decorrido, para o salvamento ao sair.
    val elapsedNow = rememberUpdatedState(elapsed)

    // Timer local: avança 1s por vez enquanto rodando.
    LaunchedEffect(running) {
        while (running) {
            delay(1000)
            elapsed += 1000
        }
    }
    // Salva o tempo acumulado ao sair da tela.
    DisposableEffect(task.id) {
        onDispose {
            val current = elapsedNow.value
            if (current != task.elapsedMs) {
                scope.launch { repo.events.updateTaskElapsed(task.id, current) }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = task.done,
            enabled = enabled,
            onCheckedChange = { scope.launch { repo.events.toggleTask(task.id) } }
        )
        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            color = if (task.done) {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
        Text(
            text = formatTimer(elapsed),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold
        )
        IconButton(
            enabled = enabled && !task.done,
            onClick = {
                if (running) {
                    running = false
                    scope.launch { repo.events.updateTaskElapsed(task.id, elapsed) }
                } else {
                    running = true
                }
            }
        ) {
            Icon(
                if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (running) "Pausar" else "Iniciar timer",
                tint = if (running) HpRed else Leaf
            )
        }
    }
}

@Composable
private fun NewMissionForm(
    onDone: () -> Unit,
    onCreate: (title: String, startMillis: Long, endMillis: Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("") }
    var end by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    FlowCard {
        SectionTitle("Nova missão")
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
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = it, color = HpRed, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val startTime = parseTime(start)
                    val endTime = parseTime(end)
                    if (title.isBlank() || startTime == null || endTime == null) {
                        error = "Preencha o título e os horários (HH:mm)."
                        return@Button
                    }
                    if (!endTime.isAfter(startTime)) {
                        error = "O fim precisa ser depois do início."
                        return@Button
                    }
                    val date = LocalDate.now(FLOW_ZONE)
                    val startMillis = date.atTime(startTime).atZone(FLOW_ZONE).toInstant().toEpochMilli()
                    val endMillis = date.atTime(endTime).atZone(FLOW_ZONE).toInstant().toEpochMilli()
                    onCreate(title.trim(), startMillis, endMillis)
                }
            ) {
                Text("Criar")
            }
            OutlinedButton(onClick = onDone) { Text("Cancelar") }
        }
    }
}

/** Converte "HH:mm" em LocalTime, ou null se inválido. */
private fun parseTime(text: String): LocalTime? = try {
    LocalTime.parse(text.trim())
} catch (_: Exception) {
    null
}
