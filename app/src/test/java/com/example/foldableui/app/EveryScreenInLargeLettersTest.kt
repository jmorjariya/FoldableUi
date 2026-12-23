package com.example.foldableui.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.everyScreen
import org.junit.Test
import org.junit.runner.RunWith

/** Runs beside the other two classes like it, because going through every screen takes a while. */
@RunWith(AndroidJUnit4::class)
class EveryScreenInLargeLettersTest {

    @Test
    fun `a narrow cover screen with large text`() = everyScreen(TestWindow.NarrowCover, fontScale = 1.5f)

    @Test
    fun `a narrow cover screen with the largest text there is`() = everyScreen(TestWindow.NarrowCover, fontScale = 2f)

    @Test
    fun `an unfolded device with large text`() = everyScreen(TestWindow.Unfolded, fontScale = 1.5f)

    @Test
    fun `a flip phone standing half open`() = everyScreen(TestWindow.FlipTabletop)
}
