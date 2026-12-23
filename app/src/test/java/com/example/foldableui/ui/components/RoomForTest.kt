package com.example.foldableui.ui.components

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.OrimeTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class RoomForTest {

    private val short = "Take a scarf."
    private val long = "Take the umbrella that stands by the door, and the boots, because the paths in the moss garden will be wet."

    @Test
    fun `a short text takes as much room as the longest one`() = runComposeUiTest {
        var text by mutableStateOf(short)
        setContent {
            OrimeTheme {
                RoomFor(listOf(short, long), Orime.type.body, Modifier.width(200.dp).testTag("room")) { Text(text, style = Orime.type.body) }
            }
        }
        val before = onNodeWithTag("room").getUnclippedBoundsInRoot()

        text = long

        assertEquals(before, onNodeWithTag("room").getUnclippedBoundsInRoot())
    }

    @Test
    fun `only the text that shows is read out`() = runComposeUiTest {
        setContent { OrimeTheme { RoomFor(listOf(short, long), Orime.type.body) { Text(short, style = Orime.type.body) } } }

        onAllNodesWithText(short).fetchSemanticsNodes().let { assertEquals(1, it.size) }
        onAllNodesWithText(long).fetchSemanticsNodes().let { assertEquals(0, it.size) }
    }
}
