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

private enum class Phase { DRIVING, SPEAKING }

class TourController(
    private val robot: RobotController,
    private val speech: SpeechManager,
    private val stops: List<TourStop>
) {
    val totalStops: Int get() = stops.size

    var state by mutableStateOf(TourState.READY)
        private set

    /** Index of the stop the robot is currently heading to / speaking at */
    var currentStop by mutableIntStateOf(0)
        private set

    private var phase = Phase.DRIVING
    private var paragraphIndex = 0

    fun startTour() {
        if (state != TourState.READY) return
        currentStop = 0
        state = TourState.ACTIVE
        driveToCurrent()
    }

    // REQ-3 + REQ-4
    fun pauseTour() {
        if (state != TourState.ACTIVE) return
        robot.stopMotion()        // stop first, then change state
        speech.stop()             // silence any script in progress
        state = TourState.PAUSED  // currentStop/phase/paragraphIndex are kept
    }

    // REQ-5
    fun resumeTour() {
        if (state != TourState.PAUSED) return
        state = TourState.ACTIVE
        when (phase) {
            Phase.DRIVING -> robot.driveToStop(currentStop, ::onArrived)  // continue the same leg
            Phase.SPEAKING -> speakCurrent()  // restart the paragraph that was playing
        }
    }

    private fun driveToCurrent() {
        phase = Phase.DRIVING
        paragraphIndex = 0
        robot.driveToStop(currentStop, ::onArrived)
    }

    private fun onArrived() {
        if (state != TourState.ACTIVE) return  // ignore late arrivals while paused
        paragraphIndex = 0
        speakCurrent()
    }

    private fun speakCurrent() {
        phase = Phase.SPEAKING
        speech.speak(
            paragraphs = stops[currentStop].paragraphs,
            startAt = paragraphIndex,
            onParagraph = { paragraphIndex = it },
            onFinished = ::onSpeechFinished
        )
    }

    private fun onSpeechFinished() {
        if (state != TourState.ACTIVE) return
        if (currentStop < totalStops - 1) {
            currentStop++
            driveToCurrent()
        } else {
            robot.stopMotion()
            phase = Phase.DRIVING
            state = TourState.READY  // placeholder; completion is REQ-23..26
        }
    }
}