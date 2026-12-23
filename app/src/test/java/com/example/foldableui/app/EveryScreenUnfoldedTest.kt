package com.example.foldableui.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.everyScreen
import org.junit.Test
import org.junit.runner.RunWith

/** Runs beside the other two classes like it, because going through every screen takes a while. */
@RunWith(AndroidJUnit4::class)
class EveryScreenUnfoldedTest {

    @Test
    fun `an unfolded device`() = everyScreen(TestWindow.Unfolded)

    @Test
    fun `a small unfolded device`() = everyScreen(TestWindow.SmallUnfolded)

    @Test
    fun `an unfolded device that is barely wide enough for two pages`() = everyScreen(TestWindow.NarrowUnfolded)

    @Test
    fun `a tabletop`() = everyScreen(TestWindow.Tabletop)
}
