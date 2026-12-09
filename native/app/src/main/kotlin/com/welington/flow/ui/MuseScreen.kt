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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.welington.flow.ai.AiContext
import com.welington.flow.ai.AssistantService
import com.welington.flow.data.ChatMessage
import com.welington.flow.data.FlowRepository
import com.welington.flow.ui.theme.HpRed
import com.welington.flow.ui.theme.Leaf
import kotlinx.coroutines.launch

@Composable
fun MuseScreen(repo: FlowRepository, assistant: AssistantService, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val messages by repo.chat.messagesFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val memories by repo.chat.memoriesFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val checkins by repo.chat.recentCheckinsFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val isOnline by assistant.isOnline.collectAsStateWithLifecycle(initialValue = false)
    val geminiKey by repo.settings.geminiApiKey.collectAsStateWithLifecycle(initialValue = "")
    val geminiModel by repo.settings.geminiModel.collectAsStateWithLifecycle(initialValue = "")

    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // Estado dos campos de IA no nível da tela: dentro do item do LazyColumn
    // ele era descartado quando o cartão saía da tela (teclado/rolagem) e o
    // texto colado se perdia antes do Salvar.
    var keyText by remember { mutableStateOf("") }
    var modelText by remember { mutableStateOf("") }
    var keySavedMessage by remember { mutableStateOf(false) }
    LaunchedEffect(geminiKey) { keyText = geminiKey }
    LaunchedEffect(geminiModel) { modelText = geminiModel }

    // Rola para a última mensagem quando chega uma nova.
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        StatusChip(
            text = if (isOnline) "IA online" else "Muse local (offline)",
            color = if (isOnline) Leaf else HpRed
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        text = "Oi, Capitão. Como está sua energia hoje?",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            items(messages, key = { it.id }) { message ->
                MessageBubble(message = message)
            }

            // Check-in de energia — fileira 1–5 + Responder, como no Flow.
            item {
                FlowCard {
                    SectionTitle("Como está sua energia?")
                    var selectedLevel by remember { mutableStateOf(checkins.firstOrNull()?.level) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (level in 1..5) {
                            val selected = selectedLevel == level
                            OutlinedButton(
                                onClick = { selectedLevel = level },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = level.toString(),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            selectedLevel?.let { level ->
                                scope.launch { repo.chat.addCheckin(level) }
                            }
                        },
                        enabled = selectedLevel != null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Responder")
                    }
                    Text(
                        text = "1 = exausto · 5 = cheio de energia",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Memória
            item {
                FlowCard {
                    SectionTitle("Memória")
                    if (memories.isEmpty()) {
                        Text(
                            text = "Nada guardado ainda.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    for (memory in memories) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = memory.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { scope.launch { repo.chat.forgetMemory(memory.id) } }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Esquecer",
                                    tint = HpRed
                                )
                            }
                        }
                    }
                    var newMemory by remember { mutableStateOf("") }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newMemory,
                            onValueChange = { newMemory = it },
                            label = { Text("Guardar na memória") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val text = newMemory.trim()
                                if (text.isNotEmpty()) {
                                    scope.launch { repo.chat.addMemory(text) }
                                    newMemory = ""
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = "Guardar memória")
                        }
                    }
                }
            }

            // Configurações da IA
            item {
                FlowCard {
                    SectionTitle("Configurações da IA")
                    OutlinedTextField(
                        value = keyText,
                        onValueChange = { keyText = it; keySavedMessage = false },
                        label = { Text("Chave Gemini") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = modelText,
                        onValueChange = { modelText = it; keySavedMessage = false },
                        label = { Text("Modelo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                repo.settings.setGeminiApiKey(keyText.trim())
                                repo.settings.setGeminiModel(modelText.trim())
                                keySavedMessage = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Salvar")
                    }
                    if (keySavedMessage) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Chave salva.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Leaf
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "A chave fica só no aparelho.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Campo de envio
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Falar com a Muse") },
                singleLine = true,
                enabled = !sending,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                enabled = !sending && input.isNotBlank(),
                onClick = {
                    val text = input.trim()
                    if (text.isEmpty()) return@IconButton
                    input = ""
                    sending = true
                    scope.launch {
                        try {
                            repo.chat.addMessage("user", text)
                            val history = messages + ChatMessage(
                                role = "user",
                                text = text,
                                createdAt = System.currentTimeMillis()
                            )
                            val contextText = AiContext.buildContextText(repo)
                            val reply = assistant.reply(history, contextText)
                            repo.chat.addMessage("assistant", reply)
                        } catch (_: Exception) {
                            repo.chat.addMessage(
                                "assistant",
                                "Não consegui responder agora. Tente de novo em instantes."
                            )
                        } finally {
                            sending = false
                        }
                    }
                }
            ) {
                Icon(Icons.Filled.Send, contentDescription = "Enviar")
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Text(
            text = if (isUser) "Você" else "Muse",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
