package com.challengeiberia.core.common

import app.cash.turbine.test
import com.challengeiberia.core.common.base.BaseViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BaseViewModelTest {

    private sealed interface TestEvent {
        data class SetText(val value: String) : TestEvent
        data object EmitEffect : TestEvent
    }

    private data class TestState(val text: String = "")

    private sealed interface TestEffect {
        data class Message(val value: String) : TestEffect
    }

    private class TestViewModel : BaseViewModel<TestState, TestEvent, TestEffect>(TestState()) {

        override fun handleEvent(event: TestEvent) {
            when (event) {
                is TestEvent.SetText -> setState { copy(text = event.value) }
                TestEvent.EmitEffect -> launch { emitEffect(TestEffect.Message(currentState.text)) }
            }
        }
    }

    @Test
    fun `given initial state when viewmodel created then state is initial`() {
        val viewModel = TestViewModel()

        assertEquals(TestState(text = ""), viewModel.uiState.value)
    }

    @Test
    fun `given SetText event when handled then state is updated`() {
        val viewModel = TestViewModel()

        viewModel.onEvent(TestEvent.SetText("hello"))

        assertEquals(TestState(text = "hello"), viewModel.uiState.value)
    }

    @Test
    fun `given EmitEffect event when handled then effect is emitted`() = runTest {
        val viewModel = TestViewModel()
        viewModel.onEvent(TestEvent.SetText("hello"))

        viewModel.effects.test {
            viewModel.onEvent(TestEvent.EmitEffect)
            assertEquals(TestEffect.Message("hello"), awaitItem())
        }
    }

    @Test
    fun `given multiple state updates when applied then state folds correctly`() {
        val viewModel = TestViewModel()

        viewModel.onEvent(TestEvent.SetText("a"))
        viewModel.onEvent(TestEvent.SetText("ab"))

        assertTrue(viewModel.uiState.value.text == "ab")
    }
}
