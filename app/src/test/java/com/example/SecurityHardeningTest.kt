package com.example

import com.example.security.CryptoVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityHardeningTest {

    @Test
    fun portalUrlAllowlistBlocksUntrustedSchemesHostsAndUserInfoSpoofs() {
        assertTrue(CryptoVault.isAllowedPortalUrl("https://rajshahieducationboard.gov.bd/"))
        assertTrue(CryptoVault.isAllowedPortalUrl("https://hsp.pmeat.gov.bd/HSP-MIS/"))
        assertTrue(CryptoVault.isAllowedPortalUrl("https://pmeat.gov.bd/"))

        assertFalse(CryptoVault.isAllowedPortalUrl("http://rajshahieducationboard.gov.bd/"))
        assertFalse(CryptoVault.isAllowedPortalUrl("https://evil.example.com/rajshahieducationboard.gov.bd"))
        assertFalse(CryptoVault.isAllowedPortalUrl("https://rajshahieducationboard.gov.bd@evil.example.com/"))
        assertFalse(CryptoVault.isAllowedPortalUrl("javascript:alert(1)"))
        assertFalse(CryptoVault.isAllowedPortalUrl("file:///data/data/com.example/files/secret"))
    }

    @Test
    fun xmlSanitizerStripsControlCharsWhilePreservingBengali() {
        val raw = "উত্তরগ্রাম\u0000 দ্বিমুখী\u0007 উচ্চ বিদ্যালয়\n২০২৬"
        val clean = CryptoVault.sanitizeXmlText(raw)
        assertEquals("উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়\n২০২৬", clean)
    }
}
