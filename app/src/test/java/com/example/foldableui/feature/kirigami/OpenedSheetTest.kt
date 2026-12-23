package com.example.foldableui.feature.kirigami

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.ui.theme.OrimeTheme
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class OpenedSheetTest {

    @Test
    fun `folding the sheet again while a cut opens leaves no hole behind`() = runComposeUiTest {
        val kirigami = KirigamiState().apply { newSheet() }
        setContent { OrimeTheme { OpenedSheet(kirigami, Modifier.size(300.dp)) } }
        fun picture() = onNodeWithContentDescription("Opened sheet").captureToImage().toPixelMap().buffer
        val blank = picture()

        mainClock.autoAdvance = false
        kirigami.cut(punch(Offset(0.5f, 0.6f), wedgeOf(kirigami.design.layers)))
        waitForIdle()
        mainClock.advanceTimeBy(60)
        kirigami.fold(layers = 6)
        waitForIdle()
        mainClock.advanceTimeBy(600)
        repeat(2) { kirigami.undo() }
        waitForIdle()
        mainClock.advanceTimeBy(4_000)

        assertArrayEquals(blank, picture())
    }
}
