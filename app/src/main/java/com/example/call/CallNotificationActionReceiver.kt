package com.example.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

const val ACTION_CALL_ANSWER = "com.example.ACTION_CALL_ANSWER"
const val ACTION_CALL_HANGUP = "com.example.ACTION_CALL_HANGUP"
const val ACTION_CALL_MUTE = "com.example.ACTION_CALL_MUTE"
const val ACTION_CALL_SPEAKER = "com.example.ACTION_CALL_SPEAKER"

class CallNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_CALL_ANSWER -> CallManager.answer()
            ACTION_CALL_HANGUP -> CallManager.rejectOrHangup()
            ACTION_CALL_MUTE -> CallManager.toggleMute()
            ACTION_CALL_SPEAKER -> CallManager.toggleSpeaker()
        }
    }
}
