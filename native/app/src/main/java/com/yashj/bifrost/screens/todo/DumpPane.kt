package com.yashj.bifrost.screens.todo

import androidx.compose.runtime.Composable
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.AppState

/** The Brain dump side of To-do (web DumpPane.tsx). The input, list and Sort it come in Task 5. */
@Composable
internal fun DumpPane(store: AppStore, s: AppState) {
    Intro("Anything that pops into your head. Get it out, sort it later.")
}
