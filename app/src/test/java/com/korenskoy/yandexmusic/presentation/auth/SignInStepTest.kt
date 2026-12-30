package com.korenskoy.yandexmusic.presentation.auth

import org.junit.Assert.assertEquals
import org.junit.Test

/** 1.0.5 (owner): the sign-in opens with the code and its QR; Yandex's page is the spare way in. */
class SignInStepTest {
    @Test
    fun theCodeComesFirst() =
        assertEquals(SignInStep.CODE, signInStep(online = true, codeWorks = true, pageWorks = true, pageChosen = false))

    @Test
    fun yandexsPageOpensWhenChosen() =
        assertEquals(SignInStep.PAGE, signInStep(online = true, codeWorks = true, pageWorks = true, pageChosen = true))

    @Test
    fun shouldTheCodeStopWorkingThePageOpensByItself() =
        assertEquals(SignInStep.PAGE, signInStep(online = true, codeWorks = false, pageWorks = true, pageChosen = false))

    @Test
    fun withoutThePageTheCodeIsAllThereIs() =
        assertEquals(SignInStep.CODE, signInStep(online = true, codeWorks = true, pageWorks = false, pageChosen = true))

    @Test
    fun withNeitherTheScreenSaysWhatToDo() =
        assertEquals(SignInStep.NO_WAY_IN, signInStep(online = true, codeWorks = false, pageWorks = false, pageChosen = false))

    @Test
    fun withoutANetworkItWaits() =
        assertEquals(SignInStep.NO_NETWORK, signInStep(online = false, codeWorks = true, pageWorks = true, pageChosen = false))
}
