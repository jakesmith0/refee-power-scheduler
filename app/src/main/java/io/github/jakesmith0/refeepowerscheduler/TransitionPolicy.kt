package io.github.jakesmith0.refeepowerscheduler

object TransitionPolicy {
    const val EARLY_TOLERANCE_MS = 5_000L
    const val OFF_EXECUTION_WINDOW_MS = 120_000L

    fun shouldExecute(
        type: TransitionType,
        plannedEpochMs: Long,
        nowEpochMs: Long,
        desiredState: DesiredState
    ): Boolean {
        return when (type) {
            TransitionType.ON -> desiredState == DesiredState.ON
            TransitionType.OFF -> {
                val delta = nowEpochMs - plannedEpochMs
                desiredState == DesiredState.OFF &&
                    delta in -EARLY_TOLERANCE_MS..OFF_EXECUTION_WINDOW_MS
            }
        }
    }
}
