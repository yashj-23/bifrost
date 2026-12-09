package com.yashj.bifrost.domain

/** The 20 colours of the prototype's PALETTE, in order. */
val PALETTE: List<String> = listOf(
    "#3B82F6", "#8B5CF6", "#F97316", "#EC4899", "#06B6D4",
    "#22C55E", "#FACC15", "#F43F5E", "#A3E635", "#6366F1",
    "#D946EF", "#14B8A6", "#FB923C", "#0EA5E9", "#C084FC",
    "#10B981", "#FF5C8A", "#FDE047", "#7DD3FC", "#E11D48",
)

/**
 * The first palette colour not used by any area, identity, routine or folder that isn't archived
 * (case-insensitive). When all 20 are taken, the least-used colour, earliest on a tie (TECH-DESIGN §3.3).
 */
fun nextColor(s: AppState): String {
    val live = s.areas.filter { !it.archived }.map { it.color } +
        s.identities.filter { !it.archived }.map { it.color } +
        s.routines.filter { !it.archived }.map { it.color } +
        s.folders.map { it.color }
    val uses = live.groupingBy { it.uppercase() }.eachCount()
    return PALETTE.minBy { uses[it] ?: 0 } // minBy keeps the first of equal minimums
}
