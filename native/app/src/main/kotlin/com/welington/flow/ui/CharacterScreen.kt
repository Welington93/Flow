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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.welington.flow.data.FlowRepository
import com.welington.flow.ui.theme.Gold
import com.welington.flow.ui.theme.HpRed
import com.welington.flow.ui.theme.Leaf
import com.welington.flow.ui.theme.ManaBlue
import kotlinx.coroutines.launch

@Composable
fun CharacterScreen(
    repo: FlowRepository,
    googleSignedIn: Boolean,
    googleEmail: String?,
    onGoogleSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val profile by repo.character.profileFlow().collectAsStateWithLifecycle(initialValue = null)
    val areas by repo.areasFlow().collectAsStateWithLifecycle(initialValue = emptyList())

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            FlowCard {
                Text(
                    text = profile?.playerName ?: "Capitão",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Trickster, O Sábio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Nível ${profile?.level ?: 1}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${(profile?.xp ?: 0) % 100} / 100 XP",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Gold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                StatBar(
                    label = "XP",
                    value = (profile?.xp ?: 0) % 100,
                    max = 100,
                    color = Gold
                )
                Spacer(modifier = Modifier.height(12.dp))
                LabeledValue("Sequência", "${profile?.streakDays ?: 0} dias")
                Spacer(modifier = Modifier.height(12.dp))
                StatBar(
                    label = "HP",
                    value = profile?.hp ?: 100,
                    max = profile?.maxHp ?: 100,
                    color = HpRed
                )
                Spacer(modifier = Modifier.height(8.dp))
                StatBar(
                    label = "Mana",
                    value = profile?.mana ?: 50,
                    max = profile?.maxMana ?: 100,
                    color = ManaBlue
                )
                Spacer(modifier = Modifier.height(12.dp))
                LabeledValue("Ouro", "${profile?.gold ?: 0}")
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
                        IconButton(onClick = { scope.launch { repo.deleteArea(area) } }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Excluir ${area.name}",
                                tint = HpRed
                            )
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
