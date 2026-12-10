package com.yashj.bifrost.app

/** A bottom sheet. Each slice adds its own. */
interface Sheet

data class ToastAction(val label: String, val run: () -> Unit)

data class Toast(val id: Long, val text: String, val action: ToastAction? = null)

/** What is on screen besides the data. Never saved. */
data class UiState(
    val sheet: Sheet? = null,
    /** Queued; the host shows the first for 1.7 s, or 5 s when it has an action (Undo). */
    val toasts: List<Toast> = emptyList(),
    /** Three saves in a row failed: the sticky banner offers Export backup. */
    val saveFailed: Boolean = false,
    /** Play cards, full screen over everything: the folder and its cards, fixed when it opened. */
    val player: Play? = null,
) {
    val toast: Toast? get() = toasts.firstOrNull()
}

/** A Play cards run: the folder it plays and the card ids, depth first, fixed when it opens. */
data class Play(val folderId: String, val cardIds: List<String>)
