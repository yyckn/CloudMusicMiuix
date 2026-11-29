package com.hypermusic.miuix.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DevelopmentVersionWarningTest {
    @Test fun warnsForEachUnconfirmedDevelopmentVersion() {
        for (version in listOf("2.2.0-dev2", "2.2.0-beta.1", "v2.2.0-ALPHA3", "2.2.0beta2")) {
            assertTrue(version, shouldShowDevelopmentWarning(version, null))
            assertTrue(version, shouldShowDevelopmentWarning(version, "2.2.0-dev1"))
            assertFalse(version, shouldShowDevelopmentWarning(version, version))
        }
    }

    @Test fun skipsVersionsWithoutDevelopmentSuffixes() {
        for (version in listOf("2.2.0", "v2.2.0", "2.2.0-rc1", "2.2.0+dev-build")) {
            assertFalse(version, shouldShowDevelopmentWarning(version, null))
        }
    }
}
