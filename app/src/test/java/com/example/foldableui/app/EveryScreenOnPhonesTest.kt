package com.example.foldableui.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.everyScreen
import org.junit.Test
import org.junit.runner.RunWith

/** Runs beside the other two classes like it, because going through every screen takes a while. */
@RunWith(AndroidJUnit4::class)
class EveryScreenOnPhonesTest {

    @Test
    fun `phones with a tall screen`() = everyScreen(TestWindow.GalaxyS26Ultra)

    @Test
    fun `a narrow cover screen`() = everyScreen(TestWindow.NarrowCover)

    @Test
    fun `a phone lying on its side`() = everyScreen(TestWindow.PhoneLandscape)

    @Test
    fun `a small phone lying on its side`() = everyScreen(TestWindow.SmallPhoneLandscape)
}
