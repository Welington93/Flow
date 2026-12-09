package com.welington.flow.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.welington.flow.data.DamageRule
import com.welington.flow.data.FlowRepository
import com.welington.flow.data.GameRules
import com.welington.flow.ui.theme.Gold
import com.welington.flow.ui.theme.Marcellus
import kotlinx.coroutines.launch

/**
 * Configurações — aberta pela engrenagem ao lado do avatar, como no Flow.
 * Só o que não tem outra porta ganha um tile: Dano, Escala e o modo
 * escuro. Assistente e Ouro vivem na barra de baixo.
 */
@Composable
fun SettingsScreen(repo: FlowRepository, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var screen by remember { mutableStateOf("grid") }
    val darkMode by repo.settings.darkMode.collectAsStateWithLifecycle(initialValue = false)
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (screen == "grid") onBack() else screen = "grid" }) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Voltar")
                }
                Text(
                    text = when (screen) {
                        "dano" -> "Dano"
                        "escala" -> "Escala"
                        else -> "Configurações"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = Marcellus,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (screen) {
            "grid" -> {
                item {
                    SettingsTile(
                        name = "Dano",
                        icon = Icons.Filled.SportsMartialArts,
                        onClick = { screen = "dano" }
                    )
                }
                item {
                    SettingsTile(
                        name = "Escala",
                        icon = Icons.Filled.Schedule,
                        onClick = { screen = "escala" }
                    )
                }
                item {
                    FlowCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    if (darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = null,
                                    tint = Gold
                                )
                                Text(
                                    text = if (darkMode) "Modo claro" else "Modo escuro",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Switch(
                                checked = darkMode,
                                onCheckedChange = { scope.launch { repo.settings.setDarkMode(it) } }
                            )
                        }
                    }
                }
            }
            "dano" -> {
                item { DamageEditor(repo = repo) }
            }
            "escala" -> {
                item { WorkScaleEditor(repo = repo) }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsTile(name: String, icon: ImageVector, onClick: () -> Unit) {
    FlowCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Gold)
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = Marcellus
            )
        }
    }
}

/** Tela de Dano: uma linha por área, todas as áreas (decisão 11). */
@Composable
private fun DamageEditor(repo: FlowRepository) {
    val scope = rememberCoroutineScope()
    val areas by repo.areasFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val rules by repo.damageRulesFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val ruleByArea = remember(rules) { rules.associateBy { it.areaName } }

    FlowCard {
        SectionTitle("Dano por área")
        if (areas.isEmpty()) {
            Text(text = "Nenhuma área ainda.", style = MaterialTheme.typography.bodyMedium)
        }
        for (area in areas) {
            DamageRow(
                areaName = area.name,
                rule = ruleByArea[area.name],
                onSave = { minutes, damage ->
                    scope.launch { repo.setDamageRule(area.name, minutes, damage) }
                }
            )
        }
    }
}

@Composable
private fun DamageRow(
    areaName: String,
    rule: DamageRule?,
    onSave: (minutes: Int, damage: Int) -> Unit
) {
    var minutes by remember(areaName, rule) {
        mutableStateOf((rule?.minutes ?: GameRules.DEFAULT_DAMAGE_MINUTES).toString())
    }
    var damage by remember(areaName, rule) {
        mutableStateOf((rule?.damage ?: GameRules.DEFAULT_DAMAGE).toString())
    }
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = areaName,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = minutes,
                onValueChange = { minutes = it.filter { c -> c.isDigit() } },
                label = { Text("Minutos") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = damage,
                onValueChange = { damage = it.filter { c -> c.isDigit() } },
                label = { Text("Dano") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val m = minutes.toIntOrNull()
                    val d = damage.toIntOrNull()
                    if (m != null && d != null) onSave(m, d)
                }
            ) {
                Text("Salvar")
            }
        }
    }
}

/** Tela de Escala: a escala de trabalho configurável (decisão 18). */
@Composable
private fun WorkScaleEditor(repo: FlowRepository) {
    val scope = rememberCoroutineScope()
    val anchor by repo.settings.workAnchorDate
        .collectAsStateWithLifecycle(initialValue = GameRules.DEFAULT_WORK_ANCHOR_DATE)
    val period by repo.settings.workPeriodHours
        .collectAsStateWithLifecycle(initialValue = GameRules.DEFAULT_WORK_PERIOD_HOURS)
    val work by repo.settings.workHours
        .collectAsStateWithLifecycle(initialValue = GameRules.DEFAULT_WORK_HOURS)

    var anchorText by remember(anchor) { mutableStateOf(anchor) }
    var periodText by remember(period) { mutableStateOf(period.toString()) }
    var workText by remember(work) { mutableStateOf(work.toString()) }

    FlowCard {
        SectionTitle("Escala de trabalho")
        OutlinedTextField(
            value = anchorText,
            onValueChange = { anchorText = it },
            label = { Text("Data-âncora (AAAA-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = periodText,
                onValueChange = { periodText = it.filter { c -> c.isDigit() } },
                label = { Text("Período (horas)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = workText,
                onValueChange = { workText = it.filter { c -> c.isDigit() } },
                label = { Text("Trabalho (horas)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                val p = periodText.toIntOrNull()
                val w = workText.toIntOrNull()
                if (p != null && w != null && anchorText.isNotBlank()) {
                    scope.launch { repo.settings.setWorkSchedule(anchorText.trim(), p, w) }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Salvar")
        }
    }
}
