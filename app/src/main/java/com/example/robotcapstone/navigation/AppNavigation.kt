package com.example.robotcapstone.navigation

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.example.robotcapstone.screens.BobcatFaceMode
import com.example.robotcapstone.screens.CatFace
import com.example.robotcapstone.screens.MainScreen

enum class ScreenState {
    FACE_IDLE,
    DASHBOARD,
    FACE_TALKING
}

@Composable
fun AppNavigation() {
    var currentScreen by remember { mutableStateOf(ScreenState.FACE_IDLE) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stops = remember { loadTourStops(context) }
    val speech = remember { SpeechManager(context) }
    DisposableEffect(Unit) { onDispose { speech.shutdown() } }

    // Simulated robot for now; swap SimulatedRobot for the real ROS 2 controller later
    val tour = remember { TourController(SimulatedRobot(scope), speech, stops) }

    LaunchedEffect(tour.state, tour.currentStop) {
        android.util.Log.d("Tour", "state=${tour.state} stop=${tour.currentStop}")
    }

    // Go back to the idle face when the tour finishes
    LaunchedEffect(tour.state) {
        if (tour.state == TourState.READY && currentScreen == ScreenState.FACE_TALKING) {
            currentScreen = ScreenState.FACE_IDLE
        }
    }

    when (currentScreen) {
        ScreenState.FACE_IDLE -> {
            CatFace(
                mode = BobcatFaceMode.IDLE_BLINKING,
                onFaceClick = {
                    currentScreen = ScreenState.DASHBOARD
                }
            )
        }
        ScreenState.DASHBOARD -> {
            MainScreen(
                stopNames = stops.map { it.name },
                status = when (tour.state) {
                    TourState.READY -> "Ready"
                    TourState.ACTIVE -> "Touring"
                    TourState.PAUSED -> "Paused"
                },
                currentStopIndex = if (tour.state == TourState.READY) null else tour.currentStop,
                onStartTour = {
                    if (tour.state == TourState.READY) {
                        tour.startTour()
                        currentScreen = ScreenState.FACE_TALKING
                    }
                },
                onPauseTour = {
                    if (tour.state == TourState.ACTIVE) {
                        tour.pauseTour()
                        currentScreen = ScreenState.FACE_IDLE
                    }
                },
                onResumeTour = {
                    if (tour.state == TourState.PAUSED) {
                        tour.resumeTour()
                        currentScreen = ScreenState.FACE_TALKING
                    }
                }
            )
        }
        ScreenState.FACE_TALKING -> {
            CatFace(
                mode = BobcatFaceMode.TALKING,
                onFaceClick = {
                    currentScreen = ScreenState.DASHBOARD
                }
            )
        }
    }
}