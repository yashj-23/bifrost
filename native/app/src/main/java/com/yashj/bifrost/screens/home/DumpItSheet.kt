package com.yashj.bifrost.screens.home

import androidx.compose.runtime.Composable
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.app.Sheet
import com.yashj.bifrost.screens.todo.DumpInput

data object DumpIt : Sheet

/** "Dump it", from Home's + button (web DumpItSheet.tsx): the brain dump's input in a sheet. It closes after one item. */
@Composable
fun DumpItSheet(store: AppStore) {
    com.yashj.bifrost.ui.Sheet(onClose = store::closeSheet, title = "Dump it") {
        DumpInput(store) {
            store.toast("In your brain dump")
            store.closeSheet()
        }
    }
}
