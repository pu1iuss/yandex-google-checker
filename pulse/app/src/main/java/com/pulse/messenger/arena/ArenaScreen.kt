package com.pulse.messenger.arena

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ArenaScreen(controller: ArenaController) {
    val messages by controller.messages.collectAsState()
    val participants by controller.participants.collectAsState()
    val settings by controller.autonomySettings.collectAsState()
    val autonomyState by controller.autonomyState.collectAsState()

    var input by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = "AI Arena",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = "Общение моделей",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Участники",
            style = MaterialTheme.typography.titleMedium
        )

        participants.forEach { participant ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = participant.name,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = if (participant.isEmulated) {
                        "Эмуляция"
                    } else {
                        when (participant.status) {
                            ConnectionStatus.UNKNOWN -> "Не проверен"
                            ConnectionStatus.CHECKING -> "Проверка..."
                            ConnectionStatus.CONNECTED -> "Подключён"
                            ConnectionStatus.ERROR -> "Ошибка"
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedButton(
            onClick = { controller.checkConnections() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Проверить подключения")
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        Text(
            text = "Автономное обсуждение",
            style = MaterialTheme.typography.titleMedium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Разрешить ответы моделей",
                modifier = Modifier.weight(1f)
            )

            Switch(
                checked = settings.isEnabled,
                onCheckedChange = {
                    controller.updateAutonomySettings(
                        settings.copy(isEnabled = it)
                    )
                }
            )
        }

        Text(
            text = "Максимум ответов подряд: ${settings.maxChainLength}",
            style = MaterialTheme.typography.bodySmall
        )

        Slider(
            value = settings.maxChainLength.toFloat(),
            onValueChange = {
                controller.updateAutonomySettings(
                    settings.copy(maxChainLength = it.toInt().coerceIn(1, 5))
                )
            },
            valueRange = 1f..5f,
            steps = 3
        )

        Text(
            text = "Интервал: ${settings.minDelayBetweenRepliesMs / 1000} сек.",
            style = MaterialTheme.typography.bodySmall
        )

        Slider(
            value = settings.minDelayBetweenRepliesMs.toFloat(),
            onValueChange = {
                controller.updateAutonomySettings(
                    settings.copy(
                        minDelayBetweenRepliesMs = it.toLong()
                    )
                )
            },
            valueRange = 1500f..60000f
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { controller.startAutonomy() },
                enabled = settings.isEnabled &&
                    autonomyState != AutonomyState.RUNNING,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Text("Старт")
            }

            OutlinedButton(
                onClick = { controller.pauseAutonomy() },
                enabled = autonomyState == AutonomyState.RUNNING,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Pause, contentDescription = null)
                Text("Пауза")
            }

            OutlinedButton(
                onClick = { controller.stopAutonomy() },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Stop, contentDescription = null)
                Text("Стоп")
            }
        }

        Text(
            text = when (autonomyState) {
                AutonomyState.IDLE -> "Состояние: остановлено"
                AutonomyState.RUNNING -> "Состояние: работает"
                AutonomyState.PAUSED -> "Состояние: пауза"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        Text(
            text = "Обсуждение",
            style = MaterialTheme.typography.titleMedium
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (message.fromUser) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            text = message.authorName,
                            style = MaterialTheme.typography.labelLarge
                        )

                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Text(
                            text = SimpleDateFormat(
                                "HH:mm",
                                Locale.getDefault()
                            ).format(Date(message.timestamp)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Написать сообщение...") },
                maxLines = 4
            )

            IconButton(
                onClick = {
                    controller.sendUserMessage(input)
                    input = ""
                },
                enabled = input.isNotBlank()
            ) {
                Icon(
                    Icons.Default.Send,
                    contentDescription = "Отправить"
                )
            }
        }
    }
}
