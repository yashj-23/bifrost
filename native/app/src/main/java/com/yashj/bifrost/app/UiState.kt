package com.yashj.bifrost.app

/** A bottom sheet. Each slice adds its own. */
sealed interface Sheet

data class ToastAction(val label: String, val run: () -> Unit)

data class Toast(val id: Long, val text: String, val action: ToastAction? = null)

/** What is on screen besides the data. Never saved. */
data class UiState(
    val sheet: Sheet? = null,
    /** Queued; the host shows the first for 1.7 s, or 5 s when it has an action (Undo). */
    val toasts: List<Toast> = emptyList(),
    /** Three saves in a row failed: the sticky banner offers Export backup. */
    val saveFailed: Boolean = false,
) {
    val toast: Toast? get() = toasts.firstOrNull()
}
