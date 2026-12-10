package com.yashj.bifrost.screens.todo

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.yashj.bifrost.TestApp
import com.yashj.bifrost.domain.homeTodoArea
import com.yashj.bifrost.domain.orderedAreas
import com.yashj.bifrost.nav.Area
import com.yashj.bifrost.nav.Section
import com.yashj.bifrost.nav.SectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Edit area, from the pen on the area page (web EditAreaSheet.tsx).
class EditAreaTest {
    @get:Rule val rule = createComposeRule()

    private fun open(): Pair<TestApp, String> {
        val app = TestApp(rule)
        val id = orderedAreas(app.s)[0].id
        app.open(Section(SectionId.Todo), Area(id))
        rule.onNodeWithContentDescription("Edit area").performClick()
        rule.waitForIdle()
        return app to id
    }

    @Test fun keywordsSavedTrimmedLowercase() {
        val (app, id) = open()
        rule.onNodeWithContentDescription("Area name").performTextClearance()
        rule.onNodeWithContentDescription("Area name").performTextInput("Uni")
        rule.onNodeWithContentDescription("Keywords").performTextClearance()
        rule.onNodeWithContentDescription("Keywords").performTextInput(" Exam,  CHAPTER , exam,, ")
        rule.onNodeWithText("Save").performScrollTo().performClick()
        rule.waitForIdle()
        val a = app.s.areas.first { it.id == id }
        assertEquals("Uni", a.name)
        assertEquals(listOf("exam", "chapter"), a.keywords)
        assertNull(app.store.ui.value.sheet)
    }

    // Review Focus 4: it leaves To-do, the priorities and the Home card; its steps stay stored.
    @Test fun archiveArea() {
        val (app, id) = open()
        val name = app.s.areas.first { it.id == id }.name
        val steps = app.s.steps.count { it.areaId == id }
        rule.onNodeWithText("Archive area").performScrollTo().performClick()
        rule.onNodeWithText("Archive $name? Its steps are kept.").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(app.s.areas.first { it.id == id }.archived)
        assertTrue(app.s.priorities.none { it.areaId == id })
        assertNotEquals(id, homeTodoArea(app.s)?.id)
        assertEquals(steps, app.s.steps.count { it.areaId == id })
        assertEquals(listOf(Section(SectionId.Todo)), app.nav.stack)
        rule.onNodeWithText(name).assertDoesNotExist()
    }
}
