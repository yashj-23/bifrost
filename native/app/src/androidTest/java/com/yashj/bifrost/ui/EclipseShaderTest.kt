package com.yashj.bifrost.ui

import android.graphics.RuntimeShader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.test.filters.SdkSuppress
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.nav.IdentityPage
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import com.yashj.bifrost.ui.eclipse.ECLIPSE_AGSL
import com.yashj.bifrost.ui.eclipse.EclipseFrame
import com.yashj.bifrost.ui.eclipse.setEclipse
import org.junit.Rule
import org.junit.Test

// N8: the F1 eclipse (AGSL). Compiling it on the device catches shader errors and misnamed uniforms.
class EclipseShaderTest {
    @get:Rule val rule = createComposeRule()

    @SdkSuppress(minSdkVersion = 33)
    @Test fun eclipseShaderCompilesAndTakesEveryUniform() {
        val s = RuntimeShader(ECLIPSE_AGSL)
        s.setEclipse(EclipseFrame(width = 1080f, height = 2300f, density = 2.75f, t = .6f, m = .3f, timeS = 1.5f, center = Offset(540f, 700f),
            photoRadiusDp = 79f, color = Color(0xFF8B5CF6), noteBox = floatArrayOf(196f, 400f, 184f, 250f)))
    }

    private fun holdRing(app: TestApp, reduced: Boolean) {
        app.nav.reduced = reduced
        val id = app.s.identities.first { it.name == "Independent Engineer" }.id
        app.open(Section(SectionId.Identity), IdentityPage(id))
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(4300)
        val ring = rule.onNodeWithContentDescription("Independent Engineer photo")
        ring.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(2000)
        ring.performTouchInput { up() } // the eclipse eases back from half way, so it is still there
        rule.mainClock.advanceTimeBy(50)
    }

    @SdkSuppress(minSdkVersion = 33)
    @Test fun holdingDrawsTheEclipse() {
        holdRing(TestApp(rule), reduced = false)
        rule.onNode(hasTestTag("eclipse")).assertExists()
    }

    @Test fun reducedMotionDrawsNoShader() {
        holdRing(TestApp(rule), reduced = true)
        rule.onNode(hasTestTag("eclipse")).assertDoesNotExist()
        rule.onNode(hasTestTag("eclipseDim")).assertExists()
    }
}
