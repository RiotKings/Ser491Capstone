package com.example.robotcapstone.navigation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TourControllerTest {
    private class RecordingRobot : RobotController {
        val goals = mutableListOf<Int>()
        val arrivals = mutableListOf<() -> Unit>()
        var stopCount = 0
        var onStop: () -> Unit = {}

        override fun driveToStop(stopIndex: Int, onArrived: () -> Unit) {
            goals += stopIndex
            arrivals += onArrived
        }

        override fun stopMotion() {
            stopCount++
            onStop()
        }
    }

    @Test fun pausePreservesProgressAndResumeReissuesSameGoal() {
        val robot = RecordingRobot()
        val tour = TourController(robot, totalStops = 3)
        tour.startTour()
        robot.arrivals[0]()
        val interrupted = robot.arrivals[1]
        robot.onStop = interrupted // A callback delivered synchronously during cancellation.
        tour.pauseTour()
        tour.pauseTour()

        interrupted()
        assertEquals(TourState.PAUSED, tour.state)
        assertEquals(1, tour.currentStop)
        assertEquals(listOf(0), tour.completedStops)
        assertEquals(1, tour.currentGoal)
        assertEquals(1, robot.stopCount)
        assertEquals(listOf(0, 1), robot.goals)
        tour.resumeTour()
        tour.resumeTour()
        interrupted()
        assertEquals(listOf(0, 1, 1), robot.goals)
        assertEquals(listOf(0), tour.completedStops)
        robot.arrivals.last()()
        assertEquals(listOf(0, 1), tour.completedStops)
        assertEquals(2, tour.currentGoal)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun simulatedRobotHoldsProgressForSixtySeconds() = runTest {
        val tour = TourController(SimulatedRobot(this), totalStops = 3)
        tour.startTour()
        advanceTimeBy(5_000)
        assertEquals(1, tour.currentStop)
        assertEquals(listOf(0), tour.completedStops)
        assertEquals(1, tour.currentGoal)
        tour.pauseTour()
        advanceTimeBy(60_000)
        runCurrent()
        assertEquals(TourState.PAUSED, tour.state)
        assertEquals(1, tour.currentStop)
        assertEquals(listOf(0), tour.completedStops)
        assertEquals(1, tour.currentGoal)
        tour.resumeTour()
        advanceTimeBy(4_000)
        runCurrent()
        assertEquals(listOf(0, 1), tour.completedStops)
        assertEquals(2, tour.currentGoal)
        tour.pauseTour()
    }

    @Test fun completedTourResetsHistoryOnNextStartAndRejectsOldCallbacks() {
        val robot = RecordingRobot()
        val tour = TourController(robot, totalStops = 1)
        tour.startTour()
        val firstArrival = robot.arrivals.single()
        robot.onStop = firstArrival
        firstArrival()
        assertEquals(TourState.READY, tour.state)
        assertNull(tour.currentGoal)
        assertEquals(listOf(0), tour.completedStops)
        tour.startTour()
        firstArrival()
        assertEquals(TourState.ACTIVE, tour.state)
        assertEquals(emptyList<Int>(), tour.completedStops)
        assertEquals(0, tour.currentGoal)
    }
}
