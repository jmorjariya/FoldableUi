package com.example.foldableui.app

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.LayoutDirection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.StateRestorationTester
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTextExactly
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.foldableui.testing.TestWindow
import com.example.foldableui.testing.assertShowing
import com.example.foldableui.testing.runOrime
import com.example.foldableui.testing.setWindow
import com.example.foldableui.ui.fold.PageInsets
import com.example.foldableui.ui.fold.foldEnvironment
import com.example.foldableui.ui.theme.OnSheet
import com.example.foldableui.ui.theme.Orime
import com.example.foldableui.ui.theme.OrimeTheme
import com.example.foldableui.ui.theme.Sheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class ShellTest {

    private val tabs = listOf("Today", "Calendar", "Pack", "Mail", "Music")

    @Test
    fun `the dock lies along the bottom of a phone`() = runOrime(TestWindow.GalaxyS26Ultra) {
        val bounds = tabs.map { tab(it).getUnclippedBoundsInRoot() }

        assertEquals(1, bounds.map { it.top }.toSet().size)
        assertTrue(bounds.zipWithNext().all { (left, right) -> left.right <= right.left })
        assertTrue(bounds.all { it.top > 780.dp && it.bottom < 891.dp })
    }

    @Test
    fun `the dock stands beside the page on an unfolded device`() = runOrime(TestWindow.Unfolded) {
        val bounds = tabs.map { tab(it).getUnclippedBoundsInRoot() }

        assertTrue(bounds.zipWithNext().all { (upper, lower) -> upper.bottom <= lower.top })
        assertTrue(bounds.all { it.right < 84.dp && it.left >= 0.dp })
    }

    @Test
    fun `the dock keeps to the first of two narrow pages`() = runOrime(TestWindow.NarrowUnfolded) {
        val bounds = tabs.map { tab(it).getUnclippedBoundsInRoot() }

        assertEquals(1, bounds.map { it.top }.toSet().size)
        assertTrue("$bounds", bounds.all { it.left >= 0.dp && it.right <= 336.5.dp && it.width >= 48.dp })
    }

    @Test
    fun `the side dock fits between the system bars of a phone lying on its side`() {
        setWindow(TestWindow.SmallPhoneLandscape)
        runComposeUiTest {
            val bars = PageInsets(top = 24.dp, bottom = 24.dp)
            val fold = foldEnvironment(TestWindow.SmallPhoneLandscape.size, hinge = null, hasDock = true, bars)
            setContent { OrimeTheme { OnSheet(Destination.Today.colors(Orime.paper, Sheet.Vermilion)) { Dock(Destination.Today, fold, bars) {} } } }
            val bounds = tabs.map { tab(it).getUnclippedBoundsInRoot() }

            assertTrue("$bounds", bounds.all { it.top >= 24.dp && it.bottom <= 336.dp && it.height >= 48.dp })
        }
    }

    @Test
    fun `a device set to a language that runs right to left shows the pages in the same order`() {
        fun places(direction: LayoutDirection) = buildList {
            setWindow(TestWindow.Unfolded)
            runComposeUiTest {
                setContent {
                    DeviceConfigurationOverride(DeviceConfigurationOverride.LayoutDirection(direction)) {
                        OrimeApp(listOf(Destination.Today), TestWindow.Unfolded.hinge)
                    }
                }
                addAll(listOf("Today", "Music", "Show the way", "Clear all day").map { onNodeWithText(it, useUnmergedTree = true).getUnclippedBoundsInRoot() })
            }
        }

        assertEquals(places(LayoutDirection.Ltr), places(LayoutDirection.Rtl))
    }

    @Test
    fun `a second tap on Back while the screen is closing does nothing more`() =
        runOrime(TestWindow.GalaxyS26Ultra, Destination.Today, Destination.Pack, Destination.Reader) {
            mainClock.autoAdvance = false
            onNodeWithContentDescription("Back").performClick()
            mainClock.advanceTimeBy(120)
            onNodeWithContentDescription("Back").performClick()
            mainClock.autoAdvance = true
            waitForIdle()

            assertShowing(Destination.Pack)
        }

    @Test
    fun `every sheet in the pack opens its own screen`() = runOrime(TestWindow.GalaxyS26Ultra, Destination.Today) {
        Destination.packed.forEach { destination ->
            tab("Pack").performClick()
            assertShowing(Destination.Pack)

            sheet(destination).performScrollTo().performClick()

            assertShowing(destination)
            if (destination.isImmersive) onNode(hasContentDescription("Back")).performClick()
        }
    }

    @Test
    fun `the dock marks the pack while one of its sheets is open`() =
        runOrime(TestWindow.Unfolded, Destination.Today, Destination.Pack, Destination.Wallet) {
            tab("Pack").assertIsSelected()
        }

    @Test
    fun `system back returns from a sheet to the pack`() {
        setWindow(TestWindow.GalaxyS26Ultra)
        runAndroidComposeUiTest<ComponentActivity> {
            setContent { OrimeApp(start = listOf(Destination.Today, Destination.Pack, Destination.Wallet), hinge = null) }

            runOnUiThread { activity!!.onBackPressedDispatcher.onBackPressed() }
            waitForIdle()

            assertShowing(Destination.Pack)
        }
    }

    @Test
    fun `the open screen survives unfolding and folding again`() = runComposeUiTest {
        var window by mutableStateOf(TestWindow.GalaxyS26Ultra)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                OrimeApp(start = listOf(Destination.Today), hinge = window.hinge)
            }
        }
        tab("Mail").performClick()

        listOf(TestWindow.Unfolded, TestWindow.Tabletop, TestWindow.GalaxyS26Ultra).forEach {
            window = it
            waitForIdle()
            assertShowing(Destination.Mail)
        }
    }

    @Test
    fun `an open screen spreads over both pages as soon as the device unfolds`() = runComposeUiTest {
        var window by mutableStateOf(TestWindow.GalaxyS26Ultra)
        setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(window.size)) {
                OrimeApp(start = listOf(Destination.Today), hinge = window.hinge)
            }
        }
        val plan = onNodeWithText("Show the way")
        val tile = onNodeWithText("Clear all day")
        assertTrue(tile.getUnclippedBoundsInRoot().left < plan.getUnclippedBoundsInRoot().right)

        window = TestWindow.Unfolded
        waitForIdle()

        assertTrue(tile.getUnclippedBoundsInRoot().left > plan.getUnclippedBoundsInRoot().right)
    }

    @Test
    fun `the open screen survives the app being killed in the background`() = runComposeUiTest {
        val restoration = StateRestorationTester(this)
        restoration.setContent { OrimeApp(start = listOf(Destination.Today), hinge = null) }
        tab("Music").performClick()

        restoration.emulateSaveAndRestore()

        assertShowing(Destination.Music)
    }

    @Test
    fun `huge text leaves every dock tab on a narrow screen and large enough to touch`() = runOrime(TestWindow.NarrowCover, fontScale = 2f) {
        val screen = onRoot().getUnclippedBoundsInRoot()
        tabs.map { tab(it).getUnclippedBoundsInRoot() }.forEach {
            assertTrue("$it", it.left >= 0.dp && it.right <= screen.right && it.bottom <= screen.bottom)
            assertTrue("$it", it.width >= 48.dp && it.height >= 48.dp)
        }
    }

    private fun ComposeUiTest.tab(label: String) = onNode(hasText(label) and hasRole(Role.Tab))

    private fun ComposeUiTest.sheet(destination: Destination) =
        onNode(hasTextExactly(destination.title) and hasRole(Role.Button))

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)
}
