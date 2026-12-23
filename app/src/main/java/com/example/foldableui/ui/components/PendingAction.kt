package com.example.foldableui.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** Something that takes a moment. [phase] is what the button that started it should show. */
@Stable
class PendingAction {

    var phase by mutableStateOf(ActionPhase.Idle)
        private set

    /** Works for a while, then runs [finish] once: also when the screen is left before it is ready. */
    suspend fun perform(finish: () -> Unit) {
        if (phase != ActionPhase.Idle) return
        phase = ActionPhase.Working
        try {
            delay(WORK_MILLIS)
            finish()
            phase = ActionPhase.Done
            delay(DONE_MILLIS)
        } finally {
            if (phase == ActionPhase.Working) finish()
            phase = ActionPhase.Idle
        }
    }

    companion object {
        const val WORK_MILLIS = 1100L
        const val DONE_MILLIS = 1300L
    }
}
