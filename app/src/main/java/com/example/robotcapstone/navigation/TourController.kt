package com.example.robotcapstone.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class TourState { READY, ACTIVE, PAUSED }

interface RobotController {
    /** Begin or continue driving toward the given stop */
    fun driveToStop(stopIndex: Int, onArrived: () -> Unit)

    /** Stop all motion immediately. */
    fun stopMotion()
}

/** Fake robot for development without hardware. Each "drive" takes a few seconds. */
class SimulatedRobot(
    private val scope: CoroutineScope,
    private val driveTimeMs: Long = 4000
) : RobotController {
    private var job: Job? = null

    override fun driveToStop(stopIndex: Int, onArrived: () -> Unit) {
        job?.cancel()
        job = scope.launch {
            delay(driveTimeMs)
            onArrived()
        }
    }

    override fun stopMotion() {
        job?.cancel()
        job = null
    }
}

class TourController(
    private val robot: RobotController,
    val totalStops: Int = 4
) {
    var state by mutableStateOf(TourState.READY)
        private set

    /** Index of the stop the robot is currently heading to */
    var currentStop by mutableIntStateOf(0)
        private set

    /** Stop indices in arrival order for this tour. */
    var completedStops by mutableStateOf(emptyList<Int>())
        private set

    /** The robot API identifies destinations by stop index. */
    val currentGoal: Int?
        get() = if (state == TourState.READY) null else currentStop

    private var driveId = 0L

    fun startTour() {
        if (state != TourState.READY) return
        completedStops = emptyList()
        currentStop = 0
        state = TourState.ACTIVE
        driveToCurrentStop()
    }

    fun pauseTour() {
        if (state != TourState.ACTIVE) return
        state = TourState.PAUSED
        robot.stopMotion()
    }

    fun resumeTour() {
        if (state != TourState.PAUSED) return
        state = TourState.ACTIVE
        driveToCurrentStop()
    }

    private fun driveToCurrentStop() {
        val id = ++driveId
        robot.driveToStop(currentStop) {
            if (state == TourState.ACTIVE && id == driveId) onArrived()
        }
    }

    private fun onArrived() {
        completedStops = completedStops + currentStop
        if (currentStop < totalStops - 1) {
            currentStop++
            driveToCurrentStop()
        } else {
            state = TourState.READY  // Placeholder for REQ-23..26.
            robot.stopMotion()
        }
    }
}
