package com.yashj.bifrost.domain

// Port of src/domain/undo.ts. Undo is an inverse operation, not a time machine (TECH-DESIGN §5).

enum class UndoKey { Steps, Cards, Dump }

/** The new state and the function that puts the item back into whatever the state is by then. */
typealias Undoable = Pair<AppState, (AppState) -> AppState>

private fun <T : Any> removeAt(list: List<T>, id: Id, idOf: (T) -> Id, with: (AppState, List<T>) -> AppState, get: (AppState) -> List<T>, s: AppState): Undoable {
    val index = list.indexOfFirst { idOf(it) == id }
    if (index < 0) return s to { later -> later }
    val item = list[index]
    val state = with(s, list.filterIndexed { i, _ -> i != index })
    return state to { later ->
        val current = get(later)
        if (current.any { idOf(it) == id }) later
        else {
            val at = minOf(index, current.size)
            with(later, current.take(at) + item + current.drop(at))
        }
    }
}

/**
 * Deletes one item and returns its undo, which re-inserts it at its old index (clamped to the current length), so
 * changes made after the delete survive. If an item with that id already exists, undo returns `later` unchanged.
 */
fun removeWithUndo(s: AppState, key: UndoKey, id: Id): Undoable = when (key) {
    UndoKey.Steps -> removeAt(s.steps, id, { it.id }, { st, l -> st.copy(steps = l) }, { it.steps }, s)
    UndoKey.Cards -> removeAt(s.cards, id, { it.id }, { st, l -> st.copy(cards = l) }, { it.cards }, s)
    UndoKey.Dump -> removeAt(s.dump, id, { it.id }, { st, l -> st.copy(dump = l) }, { it.dump }, s)
}
