package com.welington.flow.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.welington.flow.data.DailyMission
import com.welington.flow.data.DayEvent
import com.welington.flow.data.EnemyDaily
import com.welington.flow.data.EnemyProgress
import com.welington.flow.data.EventTask
import com.welington.flow.data.FlowRepository
import com.welington.flow.data.Heroes
import com.welington.flow.data.enemyHpFor
import com.welington.flow.data.enemyNameFor
import com.welington.flow.data.keywordAreaFor
import com.welington.flow.data.sceneBucketFor
import com.welington.flow.data.sceneDrawableFor
import com.welington.flow.ui.theme.HpRed
import com.welington.flow.ui.theme.Leaf
import com.welington.flow.ui.theme.Marcellus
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
    val enemyDaily by repo.enemyDailyFlow(today).collectAsStateWithLifecycle(initialValue = emptyList())
    val enemyProgress by repo.enemyProgressFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val heroId by repo.settings.heroId.collectAsStateWithLifecycle(initialValue = Heroes.TRICKSTER.id)
    val hero = Heroes.byId(heroId)

    // Refresh da manhã: acerta o dia anterior, gera as missões, o dano e a energia.
    LaunchedEffect(Unit) {
        repo.refreshToday()
    }
    LaunchedEffect(areas) {
        if (areas.isNotEmpty()) repo.missions.ensureDailyMissions(today, areas)
    }

    val dailyByArea = remember(enemyDaily) { enemyDaily.associateBy { it.areaName } }
    val progressByArea = remember(enemyProgress) { enemyProgress.associateBy { it.areaName } }
    val now = System.currentTimeMillis()
    val currentEventId = events.firstOrNull {
        it.status == "vivo" && now in it.startMillis..it.endMillis
    }?.id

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
                fontFamily = Marcellus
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
                        DailyMissionRow(mission, dailyByArea[mission.areaName])
                    }
                }
            }
        }

        // Cards das missões (eventos) do dia
        items(events, key = { it.id }) { event ->
            EventCard(
                repo = repo,
                event = event,
                daily = keywordAreaFor(event.title, areas)?.let { dailyByArea[it.name] },
                progress = keywordAreaFor(event.title, areas)?.let { progressByArea[it.name] },
                areaName = keywordAreaFor(event.title, areas)?.name,
                showHero = event.id == currentEventId,
                heroDrawable = hero.drawableRes
            )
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
private fun DailyMissionRow(mission: DailyMission, daily: EnemyDaily?) {
    val tier = daily?.tier ?: 1
    val hp = enemyHpFor(tier)
    val damage = daily?.damage ?: 0
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = mission.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).fadedDone(mission.done)
            )
            Text(
                text = if (mission.done) "Vencido" else enemyNameFor(mission.areaName, tier),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (mission.done) Leaf else MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = if (hp > 0) (damage.toFloat() / hp.toFloat()).coerceIn(0f, 1f) else 0f,
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = HpRed,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Text(
            text = "$damage / $hp",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun EventCard(
    repo: FlowRepository,
    event: DayEvent,
    daily: EnemyDaily?,
    progress: EnemyProgress?,
    areaName: String?,
    showHero: Boolean,
    heroDrawable: Int
) {
    val scope = rememberCoroutineScope()
    val tasks by repo.events.tasksForEventFlow(event.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val finished = event.status == "concluido" || event.status == "encerrado" || event.status == "cancelado"
    val bucket = sceneBucketFor(event.title, areaName)
    val tier = daily?.tier ?: progress?.tier ?: 1
    val hp = enemyHpFor(tier)
    val damage = daily?.damage ?: 0

    var confirmingReset by remember { mutableStateOf(false) }
    var confirmingCancel by remember { mutableStateOf(false) }

    FlowCard(modifier = Modifier.fadedDone(finished)) {
        Image(
            painter = painterResource(sceneDrawableFor(bucket)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(14.dp))
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = Marcellus,
                modifier = Modifier.weight(1f)
            )
            StatusChip(text = statusLabel(event.status))
        }
        Text(
            text = "${formatTime(event.startMillis)} – ${formatTime(event.endMillis)}",
            style = MaterialTheme.typography.bodyMedium
        )
        if (areaName != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = enemyNameFor(areaName, tier),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$damage / $hp",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = HpRed
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = if (hp > 0) (damage.toFloat() / hp.toFloat()).coerceIn(0f, 1f) else 0f,
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = HpRed,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        if (showHero) {
            Spacer(modifier = Modifier.height(12.dp))
            Image(
                painter = painterResource(heroDrawable),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        }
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
        if (!finished) {
            var newTaskTitle by remember { mutableStateOf("") }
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
            // Controles da sessão — os mesmos do Flow: Iniciar, Pausar,
            // Retomar, Concluir, De novo, Recomeçar e Cancelar.
            // Um só verbo de fim: Concluir (sem "Encerrar" duplicado).
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (event.sessionStatus) {
                    "running" -> {
                        OutlinedButton(onClick = { scope.launch { repo.events.pausePlay(event.id) } }) {
                            Icon(Icons.Filled.Pause, contentDescription = null)
                            Text(text = "Pausar")
                        }
                        Button(onClick = { scope.launch { repo.events.finishEvent(event.id) } }) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Text(text = "Concluir")
                        }
                    }
                    "paused" -> {
                        Button(onClick = { scope.launch { repo.events.resumePlay(event.id) } }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Text(text = "Retomar")
                        }
                        OutlinedButton(onClick = { scope.launch { repo.events.finishEvent(event.id) } }) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Text(text = "Concluir")
                        }
                    }
                    else -> {
                        Button(onClick = { scope.launch { repo.events.startPlay(event.id) } }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Text(text = "Iniciar")
                        }
                        OutlinedButton(onClick = { scope.launch { repo.events.finishEvent(event.id) } }) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Text(text = "Concluir")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (confirmingReset) {
                    OutlinedButton(
                        onClick = {
                            scope.launch { repo.events.resetEvent(event.id) }
                            confirmingReset = false
                        }
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Text(text = "Sim, recomeçar")
                    }
                    OutlinedButton(onClick = { confirmingReset = false }) {
                        Text(text = "Manter")
                    }
                } else if (event.sessionStatus != "idle") {
                    OutlinedButton(onClick = { confirmingReset = true }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Text(text = "Recomeçar")
                    }
                }
                if (confirmingCancel) {
                    OutlinedButton(
                        onClick = {
                            scope.launch { repo.events.cancelEvent(event.id) }
                            confirmingCancel = false
                        }
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Text(text = "Sim, cancelar")
                    }
                    OutlinedButton(onClick = { confirmingCancel = false }) {
                        Text(text = "Manter")
                    }
                } else {
                    OutlinedButton(onClick = { confirmingCancel = true }) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                        Text(text = "Cancelar")
                    }
                }
            }
        } else if (event.status == "concluido") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { scope.launch { repo.events.startPlay(event.id) } }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text(text = "De novo")
                }
                if (confirmingReset) {
                    OutlinedButton(
                        onClick = {
                            scope.launch { repo.events.resetEvent(event.id) }
                            confirmingReset = false
                        }
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Text(text = "Sim, recomeçar")
                    }
                    OutlinedButton(onClick = { confirmingReset = false }) {
                        Text(text = "Manter")
                    }
                } else {
                    OutlinedButton(onClick = { confirmingReset = true }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Text(text = "Recomeçar")
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun TaskRow(repo: FlowRepository, task: EventTask, enabled: Boolean) {
    val scope = rememberCoroutineScope()
    var running by remember(task.id) { mutableStateOf(false) }
    var elapsed by remember(task.id) { mutableStateOf(task.elapsedMs) }
    var showEditTimer by remember { mutableStateOf(false) }
    var editMinutes by remember { mutableStateOf(task.timerMinutes.toString()) }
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

    if (showEditTimer) {
        AlertDialog(
            onDismissRequest = { showEditTimer = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        editMinutes.toIntOrNull()?.let { minutes ->
                            scope.launch { repo.events.updateTaskTimer(task.id, minutes) }
                        }
                        showEditTimer = false
                    }
                ) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { showEditTimer = false }) { Text("Cancelar") }
            },
            title = { Text("Timer da tarefa") },
            text = {
                OutlinedTextField(
                    value = editMinutes,
                    onValueChange = { editMinutes = it.filter { c -> c.isDigit() } },
                    label = { Text("Minutos") },
                    singleLine = true
                )
            }
        )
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
        // Segurar o timer abre a edição (mesmo gesto do Flow).
        TimerText(
            text = formatTimer(elapsed),
            modifier = Modifier.combinedClickable(
                onClick = {},
                onLongClick = {
                    if (enabled && !task.done) {
                        editMinutes = task.timerMinutes.toString()
                        showEditTimer = true
                    }
                }
            )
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
        IconButton(
            enabled = enabled,
            onClick = { scope.launch { repo.events.deleteTask(task.id) } }
        ) {
            Icon(Icons.Filled.Delete, contentDescription = "Apagar tarefa", tint = HpRed)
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
