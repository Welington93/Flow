package com.welington.flow.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.welington.flow.data.FlowRepository
import com.welington.flow.data.Heroes
import com.welington.flow.data.SettingsStore
import com.welington.flow.data.lootForStreak
import com.welington.flow.data.rankForLevel
import com.welington.flow.ui.theme.Gold
import com.welington.flow.ui.theme.HpGreen
import com.welington.flow.ui.theme.Leaf
import com.welington.flow.ui.theme.ManaBlue
import com.welington.flow.ui.theme.Marcellus
import kotlinx.coroutines.launch

@Composable
fun CharacterScreen(
    repo: FlowRepository,
    googleSignedIn: Boolean,
    googleEmail: String?,
    onGoogleSignInClick: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val profile by repo.character.profileFlow().collectAsStateWithLifecycle(initialValue = null)
    val areas by repo.areasFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val heroId by repo.settings.heroId.collectAsStateWithLifecycle(initialValue = Heroes.TRICKSTER.id)
    val hero = Heroes.byId(heroId)
    val today = todayKey()
    var bossCovered by remember { mutableStateOf(0) }
    var bossTotal by remember { mutableStateOf(0) }
    val level = profile?.level ?: 1
    val xp = profile?.xp ?: 0
    val hp = profile?.hp ?: 100
    val mana = profile?.mana ?: 100
    val loot = lootForStreak(profile?.streakDays ?: 0)
    LaunchedEffect(areas, xp) {
        val (covered, total) = repo.bossProgress(today)
        bossCovered = covered
        bossTotal = total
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
                    Text(
                        text = profile?.playerName ?: "Capitão",
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = Marcellus,
                        modifier = Modifier.weight(1f)
                    )
                    // A engrenagem das Configurações, ao lado do avatar — como no Flow.
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Configurações")
                    }
                }
                Text(
                    text = hero.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Image(
                    painter = painterResource(hero.drawableRes),
                    contentDescription = hero.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${rankForLevel(level)} · Nível $level",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = Marcellus
                    )
                    Text(
                        text = "${xp % 100} / 100 XP",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Gold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                StatBar(
                    label = "XP",
                    value = xp % 100,
                    max = 100,
                    color = Gold
                )
                Spacer(modifier = Modifier.height(12.dp))
                LabeledValue("Sequência", "${profile?.streakDays ?: 0} dias")
                Spacer(modifier = Modifier.height(4.dp))
                LabeledValue("Chefe da semana", "$bossCovered/$bossTotal áreas")
                if (loot.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LabeledValue("Conquistas", loot.joinToString(" · "))
                }
                Spacer(modifier = Modifier.height(12.dp))
                StatBar(
                    label = "HP",
                    value = hp,
                    max = profile?.maxHp ?: 100,
                    color = HpGreen
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatBar(
                    label = "Mana",
                    value = mana,
                    max = profile?.maxMana ?: 100,
                    color = ManaBlue
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { scope.launch { repo.rest() } },
                    enabled = hp < 100 || mana < 100,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Descansar +25 HP · +25 mana")
                }
                Spacer(modifier = Modifier.height(12.dp))
                LabeledValue("Ouro", "${profile?.gold ?: 0} moedas")
            }
        }

        // Escolha de personagem — SÓ no APK. O Flow continua só com o Trickster.
        item {
            FlowCard {
                SectionTitle("Herói")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (option in Heroes.ALL) {
                        val selected = option.id == hero.id
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Gold else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    scope.launch { repo.settings.setHeroId(option.id) }
                                }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(option.drawableRes),
                                contentDescription = option.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = option.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        item {
            FlowCard {
                SectionTitle("Áreas em desenvolvimento")
                if (areas.isEmpty()) {
                    Text(
                        text = "Nenhuma área ainda.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                for (area in areas) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = area.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (area.keywords.isNotBlank()) {
                                Text(
                                    text = area.keywords,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                var newName by remember { mutableStateOf("") }
                var newKeywords by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nome da área") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newKeywords,
                    onValueChange = { newKeywords = it },
                    label = { Text("Palavras-chave (separadas por vírgula)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val name = newName.trim()
                        if (name.isNotEmpty()) {
                            scope.launch {
                                repo.addArea(name, newKeywords.trim())
                                newName = ""
                                newKeywords = ""
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(text = "Adicionar área")
                }
            }
        }

        item {
            FlowCard {
                SectionTitle("Conta Google")
                if (googleSignedIn) {
                    Text(
                        text = googleEmail ?: "Conectado",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Leaf
                    )
                    Text(
                        text = "Agenda sincronizada com a Minha Agenda.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = "Conecte para sincronizar a agenda.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val googleClientId by repo.settings.googleClientId
                        .collectAsStateWithLifecycle(initialValue = "")
                    var clientIdText by remember(googleClientId) {
                        mutableStateOf(
                            if (googleClientId == SettingsStore.GOOGLE_CLIENT_ID_PLACEHOLDER) ""
                            else googleClientId
                        )
                    }
                    var clientIdSaved by remember { mutableStateOf(false) }
                    OutlinedTextField(
                        value = clientIdText,
                        onValueChange = { clientIdText = it; clientIdSaved = false },
                        label = { Text("ID do cliente Google") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val id = clientIdText.trim()
                            if (id.isNotEmpty()) {
                                scope.launch {
                                    repo.settings.setGoogleClientId(id)
                                    clientIdSaved = true
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Salvar")
                    }
                    if (clientIdSaved) {
                        Text(
                            text = "ID salvo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Leaf
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onGoogleSignInClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Entrar com Google")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
