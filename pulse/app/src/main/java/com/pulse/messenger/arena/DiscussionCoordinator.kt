package com.pulse.messenger.arena

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DiscussionCoordinator(
    private val providers: List<AiProvider>,
    private val scope: CoroutineScope,
    private val storage: ArenaStorage,
    private val availableParticipants: () -> List<Participant>,
    private val onMessage: (ArenaMessage) -> Unit,
    private val onStateChange: (AutonomyState) -> Unit
) {
    private var worker: Job? = null
    private var state = AutonomyState.IDLE
    private var settings = AutonomySettings()
    private var messagesSnapshot = emptyList<ArenaMessage>()

    private var messageCounter = 0L
    private var chainCount = 0
    private var lastSpokeOrder = mutableMapOf<String, Long>()
    private var turnSeq = 0L
    private var countersDirty = false

    fun syncMessages(messages: List<ArenaMessage>) {
        messagesSnapshot = messages
        messageCounter = maxOf(
            messageCounter,
            messages.maxOfOrNull { it.id } ?: 0L
        )
    }

    fun updateSettings(newSettings: AutonomySettings) {
        settings = newSettings
    }

    fun onUserMessage() {
        countersDirty = true
    }

    fun start() {
        if (worker?.isActive == true) return

        state = AutonomyState.RUNNING
        onStateChange(state)

        worker = scope.launch {
            while (isActive) {
                if (state != AutonomyState.RUNNING || !settings.isEnabled) {
                    delay(POLL_INTERVAL_MS)
                    continue
                }

                if (countersDirty) {
                    recountFromHistory()
                    countersDirty = false
                }

                if (chainCount >= settings.maxChainLength) {
                    delay(settings.minDelayBetweenRepliesMs)
                    continue
                }

                val speaker = pickNextSpeaker()
                if (speaker == null) {
                    delay(POLL_INTERVAL_MS)
                    continue
                }

                val provider = providers.firstOrNull {
                    it.participantId == speaker.id
                }

                if (provider == null) {
                    delay(POLL_INTERVAL_MS)
                    continue
                }

                val replyText = try {
                    provider.reply(
                        history = messagesSnapshot,
                        participants = availableParticipants()
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }

                if (replyText != null && state == AutonomyState.RUNNING) {
                    chainCount++

                    val message = ArenaMessage(
                        id = ++messageCounter,
                        participantId = speaker.id,
                        authorName = speaker.name,
                        text = replyText,
                        timestamp = System.currentTimeMillis()
                    )

                    messagesSnapshot = messagesSnapshot + message
                    onMessage(message)
                    storage.saveMessages(messagesSnapshot)
                }

                delay(settings.minDelayBetweenRepliesMs)
            }
        }
    }

    fun pause() {
        if (state != AutonomyState.RUNNING) return

        state = AutonomyState.PAUSED
        onStateChange(state)
    }

    fun stop() {
        worker?.cancel()
        worker = null

        state = AutonomyState.IDLE
        chainCount = 0
        lastSpokeOrder.clear()
        countersDirty = false

        onStateChange(state)
    }

    private fun recountFromHistory() {
        val lastUserIndex = messagesSnapshot.indexOfLast { it.fromUser }

        chainCount = if (lastUserIndex >= 0) {
            messagesSnapshot.size - lastUserIndex - 1
        } else {
            0
        }

        lastSpokeOrder.clear()

        messagesSnapshot
            .drop((lastUserIndex + 1).coerceAtLeast(0))
            .filterNot { it.fromUser }
            .forEach { message ->
                lastSpokeOrder[message.participantId] = ++turnSeq
            }
    }

    private fun pickNextSpeaker(): Participant? {
        val candidates = availableParticipants()
        if (candidates.isEmpty()) return null

        return candidates.minByOrNull {
            lastSpokeOrder[it.id] ?: 0L
        }?.also {
            lastSpokeOrder[it.id] = ++turnSeq
        }
    }

    private companion object {
        const val POLL_INTERVAL_MS = 1000L
    }
}
