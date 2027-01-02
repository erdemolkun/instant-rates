package com.dynoapps.currencies.data

import com.dynoapps.currencies.TestData
import com.dynoapps.currencies.TestSources
import com.dynoapps.currencies.data.PollingRatesRepository.Companion.activeSourceTypes
import kotlin.test.Test
import kotlin.test.assertEquals

class PollingRatesRepositoryTest {

    private val sources = listOf(TestData.altinIn, TestData.yapiKredi, TestData.yapiKredi.copy(type = TestSources.TCMB, isEnabled = false))

    @Test
    fun nothingPolls_whilePollingIsOff() {
        assertEquals(emptySet<SourceType>(), activeSourceTypes(polling = false, sources))
    }

    @Test
    fun everyEnabledSourcePolls_whilePollingIsOn() {
        assertEquals(setOf(TestSources.ALTININ, TestSources.YAPIKREDI), activeSourceTypes(polling = true, sources))
    }
}
