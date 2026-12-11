package com.example.myapplication.display

import android.app.Presentation
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.PresenterUiState
import com.example.myapplication.ui.UriImage
import com.example.myapplication.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.StateFlow

/**
 * Custom Presentation rendered on a secondary display (e.g. Projector, Cast Screen, TV, HDMI monitor).
 * Displays a clean, uncluttered, full-screen slide for the audience.
 */
class ProjectorPresentation(
    outerContext: Context,
    display: Display,
    private val uiStateFlow: StateFlow<PresenterUiState>
) : Presentation(outerContext, display) {

    private lateinit var composeView: ComposeView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        composeView = ComposeView(context).apply {
            setContent {
                MyApplicationTheme {
                    val uiState by uiStateFlow.collectAsState()
                    val currentSlide = uiState.currentSlide

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (currentSlide != null) {
                            UriImage(
                                uri = currentSlide.imageUri,
                                slideTitle = currentSlide.title,
                                slideIndex = uiState.currentSlideIndex,
                                totalSlides = uiState.slides.size,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp)
                            )
                        } else {
                            Text(
                                text = "AutoClick Presenter\nReady for presentation",
                                color = Color.White,
                                style = MaterialTheme.typography.headlineLarge
                            )
                        }
                    }
                }
            }
        }
        setContentView(composeView)
    }
}

/**
 * Listens for secondary presentation displays (Projectors, Cast Screens, External Monitors)
 * and safely manages showing the ProjectorPresentation.
 */
class ProjectorDisplayManager(
    private val context: Context,
    private val uiStateFlow: StateFlow<PresenterUiState>,
    private val onProjectorStateChanged: (Boolean) -> Unit
) {
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    private var activePresentation: Presentation? = null

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            updatePresentation()
        }

        override fun onDisplayRemoved(displayId: Int) {
            updatePresentation()
        }

        override fun onDisplayChanged(displayId: Int) {
            updatePresentation()
        }
    }

    fun start() {
        try {
            displayManager.registerDisplayListener(displayListener, null)
            updatePresentation()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stop() {
        try {
            displayManager.unregisterDisplayListener(displayListener)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        dismissPresentation()
    }

    private fun updatePresentation() {
        try {
            val presentationDisplays = displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
            val secondaryDisplay = presentationDisplays.firstOrNull { display ->
                display.isValid && (display.flags and Display.FLAG_PRESENTATION) != 0
            }

            if (secondaryDisplay != null) {
                if (activePresentation?.display?.displayId != secondaryDisplay.displayId) {
                    dismissPresentation()
                    try {
                        val presentation = ProjectorPresentation(context, secondaryDisplay, uiStateFlow)
                        presentation.show()
                        activePresentation = presentation
                        onProjectorStateChanged(true)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        onProjectorStateChanged(false)
                    }
                }
            } else {
                dismissPresentation()
                onProjectorStateChanged(false)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            onProjectorStateChanged(false)
        }
    }

    private fun dismissPresentation() {
        try {
            activePresentation?.dismiss()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        activePresentation = null
        onProjectorStateChanged(false)
    }
}
