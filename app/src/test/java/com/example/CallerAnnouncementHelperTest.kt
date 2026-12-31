package com.example

import com.example.call.CallerAnnouncementHelper
import com.example.data.model.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallerAnnouncementHelperTest {

    @Test
    fun buildAnnouncementPhrase_respectsPrefixAndSimName() {
        val settings = AppSettings(
            announceCallerEnabled = true,
            announcePrefix = "اتصال من",
            announceSpeakSimName = true,
            sim1Label = "فودافون",
        )
        val phrase = CallerAnnouncementHelper.buildAnnouncementPhrase(
            settings = settings,
            callerName = "محمد علي",
            simSlot = 1,
            isSavedContact = true,
        )
        assertEquals("اتصال من محمد علي على فودافون", phrase)
    }

    @Test
    fun buildAnnouncementPhrase_emptyPrefixSpeaksNameOnly() {
        val settings = AppSettings(
            announceCallerEnabled = true,
            announcePrefix = "",
            announceSpeakSimName = false,
        )
        val phrase = CallerAnnouncementHelper.buildAnnouncementPhrase(
            settings = settings,
            callerName = "خالد",
            simSlot = 0,
            isSavedContact = true,
        )
        assertEquals("خالد", phrase)
    }

    @Test
    fun buildAnnouncementPhrase_skipsUnknownWhenDisabled() {
        val settings = AppSettings(
            announceCallerEnabled = true,
            announceUnknownCallers = false,
        )
        assertNull(
            CallerAnnouncementHelper.buildAnnouncementPhrase(
                settings = settings,
                callerName = "01012345678",
                simSlot = 1,
                isSavedContact = false,
            ),
        )
    }

    @Test
    fun buildAnnouncementPhrase_hidesNameOnLockscreenPrivacy() {
        val settings = AppSettings(
            announceCallerEnabled = true,
            hideCallerOnLockscreen = true,
            announceSpeakSimName = true,
            sim2Label = "أورنج",
        )
        val phrase = CallerAnnouncementHelper.buildAnnouncementPhrase(
            settings = settings,
            callerName = "سعيد",
            simSlot = 2,
            isSavedContact = true,
        )
        assertEquals("مكالمة واردة على أورنج", phrase)
    }

    @Test
    fun formatPreviewPhrase_andLabelsWork() {
        val settings = AppSettings(announcePrefix = "المتصل هو")
        assertTrue(CallerAnnouncementHelper.formatPreviewPhrase(settings).startsWith("المتصل هو"))
        assertEquals("بطيء", CallerAnnouncementHelper.speechRateLabel(0.7f))
        assertEquals("عادي", CallerAnnouncementHelper.speechRateLabel(1.0f))
        assertEquals("سريع", CallerAnnouncementHelper.speechRateLabel(1.2f))
        assertEquals("عميق", CallerAnnouncementHelper.pitchLabel(0.8f))
        assertEquals("طبيعي", CallerAnnouncementHelper.pitchLabel(1.0f))
        assertEquals("حاد", CallerAnnouncementHelper.pitchLabel(1.2f))
    }
}
