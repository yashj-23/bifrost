package com.yashj.bifrost.feel

/** The moments that get a sound and a haptic (TECH-DESIGN §7). N0 Task 12 adds the Android player. */
enum class Moment { Tap, Open, Close, On, Off, Done, HoldStart }

interface Feel {
    fun play(m: Moment)
    /** Starts the rising hold sound; call the result to stop it early. */
    fun hold(): () -> Unit
}

/** Records what was played (tests). */
class FakeFeel : Feel {
    val played = mutableListOf<Moment>()
    var holds = 0
    var stops = 0
    override fun play(m: Moment) { played += m }
    override fun hold(): () -> Unit { holds++; return { stops++ } }
}
