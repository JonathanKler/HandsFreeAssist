package com.example.myapplication.data

import android.net.Uri
import java.util.UUID

/**
 * Data model representing a presentation slide.
 *
 * @property id Unique identifier for the slide.
 * @property title Title or label for the slide.
 * @property imageUri Uri pointing to the uploaded image file for this slide (null if text-only / blank slide).
 * @property script Reading script / teleprompter text associated with this slide.
 * @property keywords List of up to 5 key words or phrases that trigger an automatic transition to the next slide.
 */
data class Slide(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val imageUri: Uri? = null,
    val script: String = "",
    val keywords: List<String> = emptyList()
) {
    companion object {
        const val MAX_KEYWORDS_PER_SLIDE = 5

        /**
         * Returns a list of default sample slides for testing out the presenter app.
         */
        fun getDefaultSampleSlides(): List<Slide> {
            return listOf(
                Slide(
                    title = "Slide 1: Introduction",
                    script = "Hello everyone, welcome to our presentation today. We are excited to introduce our new hands-free smart presenter app. Let's start with our vision statement.",
                    keywords = listOf("vision statement", "let's start", "welcome", "introduce", "begin")
                ),
                Slide(
                    title = "Slide 2: Market Growth",
                    script = "As shown on this slide, our market strategy focuses on seamless voice recognition and smart automation for presenters.",
                    keywords = listOf("market strategy", "automation", "seamless", "growth", "presents")
                ),
                Slide(
                    title = "Slide 3: Replacing the Clicker",
                    script = "Our app completely replaces the traditional hardware slide clicker. By listening for up to 5 custom keywords, the presentation advances automatically.",
                    keywords = listOf("replaces", "slide clicker", "traditional", "advances", "automatically")
                ),
                Slide(
                    title = "Slide 4: Conclusion & Q&A",
                    script = "Thank you all for your time and attention. We are now happy to open the floor for any questions from the audience.",
                    keywords = listOf("thank you", "questions", "conclusion", "attention", "questions and answers")
                )
            )
        }
    }
}
