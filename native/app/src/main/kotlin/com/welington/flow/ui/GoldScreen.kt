package com.welington.flow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.welington.flow.data.FlowRepository
import com.welington.flow.ui.theme.Gold
import com.welington.flow.ui.theme.HpRed
import com.welington.flow.ui.theme.Leaf
import java.time.Instant
import java.time.format.DateTimeFormatter

private val LEDGER_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

@Composable
fun GoldScreen(repo: FlowRepository, modifier: Modifier = Modifier) {
    val profile by repo.character.profileFlow().collectAsStateWithLifecycle(initialValue = null)
    val ledger by repo.gold.ledgerFlow().collectAsStateWithLifecycle(initialValue = emptyList())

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
                    text = "Ouro",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${profile?.gold ?: 0}",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = Gold
                )
                Text(
                    text = "O ouro vem das missões: play no horário, concluir eventos, completar o dia e cumprir as missões diárias.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            SectionTitle("Histórico")
        }

        if (ledger.isEmpty()) {
            item {
                Text(
                    text = "Nenhum ouro ganho ainda. Complete uma missão!",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            items(ledger, key = { it.id }) { entry ->
                FlowCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = entry.reason,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (entry.amount >= 0) "+${entry.amount}" else "${entry.amount}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (entry.amount >= 0) Leaf else HpRed
                        )
                    }
                    Text(
                        text = Instant.ofEpochMilli(entry.createdAt)
                            .atZone(FLOW_ZONE)
                            .format(LEDGER_DATE_FORMAT),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
