package com.yashj.bifrost.app

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// N9: "Allow notifications?" is asked once, only where Android needs it (13+), and never once allowed.
class NotifAskTest {
    @Test fun asksOnlyOnApi33PlusWhenNotGrantedAndNotAsked() {
        assertTrue(shouldAskNotifications(sdk = 34, granted = false, askedBefore = false))
        assertFalse(shouldAskNotifications(sdk = 34, granted = true, askedBefore = false))
        assertFalse(shouldAskNotifications(sdk = 34, granted = false, askedBefore = true))
        assertFalse(shouldAskNotifications(sdk = 32, granted = false, askedBefore = false))
    }
}
