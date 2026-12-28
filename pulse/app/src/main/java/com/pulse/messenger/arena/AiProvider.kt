package com.pulse.messenger.arena

import kotlinx.coroutines.delay

interface AiProvider {
    val participantId: String

    suspend fun checkStatus(): ConnectionStatus

    suspend fun reply(
        history: List<ArenaMessage>,
        participants: List<Participant>
    ): String?
}

class EmulatedProvider(
    override val participantId: String
) : AiProvider {

    override suspend fun checkStatus(): ConnectionStatus {
        delay(300)
        return ConnectionStatus.UNKNOWN
    }

    override suspend fun reply(
        history: List<ArenaMessage>,
        participants: List<Participant>
    ): String? {
        delay(900)

        val lastUserMessage = history.lastOrNull { it.fromUser }
            ?: return null

        val topic = lastUserMessage.text.trim()
        if (topic.isEmpty()) return null

        return when (participantId) {
            "chatgpt" ->
                "Разберём тему «$topic» по пунктам. Сначала определим главную задачу."

            "deepseek" ->
                "Я бы дополнительно проверил логику и возможные альтернативы для темы «$topic»."

            "alice" ->
                "Предлагаю рассмотреть практическую сторону вопроса «$topic»."

            "gigachat" ->
                "Можно объединить эти идеи и составить общий план по теме «$topic»."

            else ->
                "У меня есть дополнительная мысль по теме «$topic»."
        }
    }
}
