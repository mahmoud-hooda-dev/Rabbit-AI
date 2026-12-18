package com.example.assistant

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService

/**
 * Handles system-level Assistant / Side-Button Long-Press sessions by launching
 * [AssistantWakeActivity] cleanly with automatic voice recording & side-button edge lines.
 */
class RabbitVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return RabbitVoiceInteractionSession(this)
    }
}

private class RabbitVoiceInteractionSession(context: Context) : VoiceInteractionSession(context) {
    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        val wakeIntent = Intent(context, AssistantWakeActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(AssistantWakeActivity.EXTRA_FROM_SIDE_BUTTON, true)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startAssistantActivity(wakeIntent)
            } else {
                context.startActivity(wakeIntent)
            }
        } catch (_: Exception) {
            try {
                context.startActivity(wakeIntent)
            } catch (_: Exception) {
            }
        }
        hide()
    }
}
