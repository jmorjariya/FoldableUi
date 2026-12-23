package com.example.foldableui.ui.fold

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.window.layout.FoldingFeature
import androidx.window.testing.layout.FoldingFeature
import androidx.window.testing.layout.TestWindowLayoutInfo
import androidx.window.testing.layout.WindowLayoutInfoPublisherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** The one place that talks to the real window manager, checked against its own test double. */
@RunWith(AndroidJUnit4::class)
class CurrentHingeTest {

    private val windowInfo = WindowLayoutInfoPublisherRule()
    private val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(windowInfo).around(compose)

    @Test
    fun `a half-open fold reported by the system reaches the app as a hinge`() {
        var hinge: Hinge? = null
        compose.setContent { hinge = currentHinge() }
        assertNull(compose.runOnIdle { hinge })

        val fold = FoldingFeature(
            activity = compose.activity,
            state = FoldingFeature.State.HALF_OPENED,
            orientation = FoldingFeature.Orientation.VERTICAL,
        )
        windowInfo.overrideWindowLayoutInfo(TestWindowLayoutInfo(listOf(fold)))

        val seen = compose.runOnIdle { hinge }
        assertEquals(true, seen?.isHalfOpen)
        assertEquals(true, seen?.isVertical)
    }
}
