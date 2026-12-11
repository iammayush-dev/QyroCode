package ai.qyrodev.app

import ai.antigem.data.receiver.TermuxOpenReceiver as CoreOpenReceiver
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * The debug build's copy of ai.qyrocod.app.TermuxOpenReceiver: termux-open / xdg-open target this component after a
 * rootfs is rewritten for ai.qyrodev.
 */
class TermuxOpenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        CoreOpenReceiver.handleOpen(context, intent)
    }
}
