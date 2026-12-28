package com.pulse.messenger.arena

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext

class ArenaController(
    context: Context,
    private val scope: CoroutineScope
) {
    private val storage = ArenaStorage(context.applicationContext)

    private val _messages = MutableStateFlow(storage.loadMessages())
    val messages: StateFlow<List<ArenaMessage>> = _messages.asStateFlow()

    private val _participants =
        MutableStateFlow(ArenaDefaults.PARTICIPANTS)

    val participants: StateFlow<List<Participant>> =
        _participants.asStateFlow()

    private val _autonomySettings =
        MutableStateFlow(storage.loadAutonomy())

    val autonomySettings: StateFlow<AutonomySettings> =
        _autonomySettings.asStateFlow()

    private val _autonomyState =
        MutableStateFlow(AutonomyState.IDLE)

    val autonomyState: StateFlow<AutonomyState> =
        _autonomyState.asStateFlow()

    private val statusCheckJobs =
        mutableMapOf<String, Job>()

    private val providers: List<AiProvider> =
        ArenaDefaults.PARTICIPANTS.map {
            EmulatedProvider(it.id)
        }

    private val coordinator = DiscussionCoordinator(
        providers = providers,
        scope = scope,
        storage = storage,
        availableParticipants = {
            _participants.value.filter {
                it.isEmulated || it.status == ConnectionStatus.CONNECTED
            }
        },
        onMessage = { message ->
            val updated = _messages.value + message
            _messages.value = updated
            storage.saveMessages(updated)
        },
        onStateChange = { state ->
            _autonomyState.value = state
        }
    )

    init {
        coordinator.syncMessages(_messages.value)
        coordinator.updateSettings(_autonomySettings.value)
    }

    fun sendUserMessage(text: String) {
        val messageText = text.trim()
        if (messageText.isEmpty()) return

        val message = ArenaMessage(
            id = (_messages.value.maxOfOrNull { it.id } ?: 0L) + 1L,
            participantId = ArenaDefaults.USER_ID,
            authorName = "Вы",
            text = messageText,
            timestamp = System.currentTimeMillis(),
            fromUser = true
        )

        val updated = _messages.value + message
        _messages.value = updated
        storage.saveMessages(updated)

        coordinator.syncMessages(updated)
        coordinator.onUserMessage()
    }

    fun updateAutonomySettings(settings: AutonomySettings) {
        val safeSettings = settings.copy(
            maxChainLength = settings.maxChainLength.coerceIn(1, 5),
            minDelayBetweenRepliesMs = settings.minDelayBetweenRepliesMs.coerceIn(
                ArenaDefaults.MIN_DELAY_MS,
                ArenaDefaults.MAX_DELAY_MS
            )
        )

        _autonomySettings.value = safeSettings
        storage.saveAutonomy(safeSettings)
        coordinator.updateSettings(safeSettings)
    }

    fun startAutonomy() {
        if (!_autonomySettings.value.isEnabled) return
        coordinator.start()
    }

    fun pauseAutonomy() {
        coordinator.pause()
    }

    fun stopAutonomy() {
        coordinator.stop()
    }

    fun checkConnections() {
        _participants.value
            .filter { !it.isEmulated }
            .forEach { participant ->

                statusCheckJobs[participant.id]?.cancel()

                _participants.value = _participants.value.map {
                    if (it.id == participant.id) {
                        it.copy(status = ConnectionStatus.CHECKING)
                    } else {
                        it
                    }
                }

                val job = scope.launch(start = CoroutineStart.LAZY) {
                    try {
                        val result = providers
                            .firstOrNull { it.participantId == participant.id }
                            ?.checkStatus() ?: ConnectionStatus.ERROR

                        if (statusCheckJobs[participant.id] !== coroutineContext[Job]) {
                            return@launch
                        }

                        _participants.value = _participants.value.map {
                            if (it.id == participant.id) {
                                it.copy(status = result)
                            } else {
                                it
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (statusCheckJobs[participant.id] === coroutineContext[Job]) {
                            _participants.value = _participants.value.map {
                                if (it.id == participant.id) {
                                    it.copy(status = ConnectionStatus.ERROR)
                                } else {
                                    it
                                }
                            }
                        }
                    } finally {
                        if (statusCheckJobs[participant.id] === coroutineContext[Job]) {
                            statusCheckJobs.remove(participant.id)
                        }
                    }
                }

                statusCheckJobs[participant.id] = job
                job.start()
            }
    }

    fun cancelStatusChecks() {
        statusCheckJobs.values.forEach { it.cancel() }
        statusCheckJobs.clear()

        _participants.value = _participants.value.map {
            if (it.status == ConnectionStatus.CHECKING) {
                it.copy(status = ConnectionStatus.UNKNOWN)
            } else {
                it
            }
        }
    }
}
