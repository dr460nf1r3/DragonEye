package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedActions
import org.dr460nf1r3.dragoneye.core.assistant.tool.Toolbox

/**
 * One chat at a time for one view model, which calls it from the main thread. It reads the profile again for each
 * request and each write. If another user or another profile follows, it stops and forgets the chat.
 */
public class ChatEngine(
    services: ChatServices,
    toolbox: Toolbox,
    actions: SuggestedActions,
    moments: Moments,
    /** The answers end with it. */
    private val scope: CoroutineScope,
    /** A write goes on in it after the end of the screen, so it must be a scope of the process. */
    private val writes: CoroutineScope,
) {
    private val threads = services.threads
    private val conversation = Conversation(ChatCopies(services))
    private val answers =
        answersOf(
            services = services,
            toolbox = toolbox,
            conversation = conversation,
            moments = moments,
        )
    private var answer: Job? = null

    public val state: StateFlow<ChatState> = conversation.state

    init {
        services.open.add(conversation, scope)
    }

    /** What the user taps on the cards of the suggestions. */
    public val suggestions: SuggestionTaps =
        SuggestionTaps(
            desk =
                SuggestionDesk(
                    services = services,
                    actions = actions,
                    conversation = conversation,
                    moments = moments,
                ),
            state = conversation.state,
            scope = writes,
            threads = threads,
        )

    /** Does nothing while an answer runs. The [context] goes to the model unless it already has the same one. */
    public fun ask(
        question: String,
        context: ScreenContext = ScreenContext.Nothing,
    ) {
        val text = question.trim()
        if (text.isNotEmpty()) answer { answers.ask(it, text, context) }
    }

    /** What has arrived stays. */
    public fun stop() {
        end()
        keep(state.value.chat)
    }

    /** Only after a failure or a stop. */
    public fun tryAgain() {
        val end = lastEnd()
        if (end is TurnEnd.Failed || end == TurnEnd.Stopped) answer(answers::tryAgain)
    }

    /** Only after the limit of the rounds or of the length. */
    public fun continueAnswer() {
        val end = lastEnd()
        if (end == TurnEnd.LimitReached || end == TurnEnd.Incomplete) answer(answers::continueAnswer)
    }

    /** Shows a kept chat. The one of the screen stays as it is, because a list can have an older state of it. */
    public fun open(chat: Chat) {
        if (chat.id != state.value.chat?.id) show(chat.reopened())
    }

    /** The next question starts a new chat. Call it also after the user deleted the chat of the screen. */
    public fun startNew() {
        show(null)
    }

    private fun show(chat: Chat?) {
        end()
        val left = state.value.chat
        conversation.show(chat)
        keep(left)
    }

    private fun end() {
        answer?.cancel()
        conversation.stop()
    }

    private fun keep(chat: Chat?) {
        if (chat != null) writes.launch { threads.calculate { conversation.save(chat.id) } }
    }

    private fun lastEnd(): TurnEnd? =
        state.value.chat
            ?.turns
            ?.lastOrNull()
            ?.end

    private fun answer(work: suspend (Int) -> Unit) {
        val run = conversation.begin() ?: return
        answer = scope.launch { threads.calculate { work(run) } }
    }
}

private fun answersOf(
    services: ChatServices,
    toolbox: Toolbox,
    conversation: Conversation,
    moments: Moments,
): Answers {
    val start = ChatStart(services, toolbox, moments)
    val tools =
        ToolRunner(services = services, toolbox = toolbox, conversation = conversation, moments = moments)
    val loop = AnswerLoop(services = services, start = start, tools = tools, conversation = conversation)
    return Answers(
        services = services,
        start = start,
        loop = loop,
        conversation = conversation,
        moments = moments,
    )
}
