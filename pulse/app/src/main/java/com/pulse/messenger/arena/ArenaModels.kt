package com.pulse.messenger.arena

data class Participant(
    val id: String,
    val name: String,
    val tag: String,
    val isEmulated: Boolean = true,
    val status: ConnectionStatus = ConnectionStatus.UNKNOWN
)

enum class ConnectionStatus {
    UNKNOWN,
    CHECKING,
    CONNECTED,
    ERROR
}

data class ArenaMessage(
    val id: Long,
    val participantId: String,
    val authorName: String,
    val text: String,
    val timestamp: Long,
    val fromUser: Boolean = false
)

data class AutonomySettings(
    val isEnabled: Boolean = false,
    val maxChainLength: Int = 2,
    val minDelayBetweenRepliesMs: Long = 5000L
)

enum class AutonomyState {
    IDLE,
    RUNNING,
    PAUSED
}

object ArenaDefaults {
    const val USER_ID = "user"
    const val MIN_DELAY_MS = 1500L
    const val MAX_DELAY_MS = 60000L

    val PARTICIPANTS = listOf(
        Participant("chatgpt", "ChatGPT", "GPT"),
        Participant("deepseek", "DeepSeek", "DS"),
        Participant("alice", "Алиса", "ALICE"),
        Participant("gigachat", "GigaChat", "GIGA")
    )
}
