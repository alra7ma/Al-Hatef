package com.example

import com.example.data.model.AppSettings
import com.example.system.smsAddressKey
import com.example.util.ArabicPhoneUtils
import com.example.util.PinSecurityHelper
import com.example.util.SettingsJsonCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class SecurityAndReliabilityTest {

    @Test
    fun pinSecurityHelper_hashesWithSaltedPbkdf2AndVerifies() {
        val hash1 = PinSecurityHelper.hashPin("4821")
        val hash2 = PinSecurityHelper.hashPin("4821")

        assertTrue(hash1.startsWith("PBKDF2$"))
        assertEquals(4, hash1.split('$').size)
        assertNotEquals(hash1, hash2)
        assertTrue(PinSecurityHelper.verifyPinHash("4821", hash1))
        assertTrue(PinSecurityHelper.verifyPinHash("4821", hash2))
        assertFalse(PinSecurityHelper.verifyPinHash("4822", hash1))
        assertFalse(PinSecurityHelper.needsUpgrade(hash1))
    }

    @Test
    fun pinSecurityHelper_supportsLegacySha256AndFlagsUpgrade() {
        val legacy = ArabicPhoneUtils.sha256("1357")
        assertTrue(PinSecurityHelper.needsUpgrade(legacy))
        assertTrue(PinSecurityHelper.verifyPinHash("1357", legacy))
        assertFalse(PinSecurityHelper.verifyPinHash("9999", legacy))
        assertFalse(PinSecurityHelper.verifyPinHash("1357", ""))
        assertFalse(PinSecurityHelper.verifyPinHash("1357", "PBKDF2\$bad\$format"))
    }

    @Test
    fun pinSecurityHelper_escalatesLockoutDurations() {
        assertEquals(0L, PinSecurityHelper.calculateLockoutDurationMs(0))
        assertEquals(0L, PinSecurityHelper.calculateLockoutDurationMs(4))
        assertEquals(30_000L, PinSecurityHelper.calculateLockoutDurationMs(5))
        assertEquals(30_000L, PinSecurityHelper.calculateLockoutDurationMs(9))
        assertEquals(120_000L, PinSecurityHelper.calculateLockoutDurationMs(10))
        assertEquals(120_000L, PinSecurityHelper.calculateLockoutDurationMs(14))
        assertEquals(300_000L, PinSecurityHelper.calculateLockoutDurationMs(15))
        assertEquals(300_000L, PinSecurityHelper.calculateLockoutDurationMs(25))
    }

    @Test
    fun smsAddressKey_separatesShortCodesAlphanumericAndLongNumbers() {
        assertEquals("888", smsAddressKey("888"))
        assertEquals("19999", smsAddressKey("19999"))
        assertNotEquals(smsAddressKey("888"), smsAddressKey("+20888"))
        assertEquals("vodafone", smsAddressKey("Vodafone"))
        assertEquals("bankmisr", smsAddressKey(" BankMisr "))
        assertEquals(smsAddressKey("+201001234567"), smsAddressKey("01001234567"))
        assertEquals("", smsAddressKey("   "))
    }

    @Test
    fun settingsJsonCodec_omitsPinHashesWhenUnencryptedAndPreservesExistingOnDecode() {
        val original = AppSettings(
            pinEnabled = true,
            appPinHash = PinSecurityHelper.hashPin("2468"),
            decoyPinHash = PinSecurityHelper.hashPin("1111"),
        )
        val strippedJson = SettingsJsonCodec.encode(original, includePinHashes = false)
        assertFalse(strippedJson.has("appPinHash"))
        assertFalse(strippedJson.has("decoyPinHash"))
        assertFalse(strippedJson.getBoolean("pinEnabled"))

        val restoredKeepingLocalPin = SettingsJsonCodec.decode(strippedJson, original)
        assertTrue(restoredKeepingLocalPin.pinEnabled)
        assertEquals(original.appPinHash, restoredKeepingLocalPin.appPinHash)
        assertEquals(original.decoyPinHash, restoredKeepingLocalPin.decoyPinHash)

        val encryptedJson = SettingsJsonCodec.encode(original, includePinHashes = true)
        assertTrue(encryptedJson.has("appPinHash"))
        assertEquals(original.appPinHash, encryptedJson.getString("appPinHash"))
    }
}
