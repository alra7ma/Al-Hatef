package com.example.system

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.AppTab

object TabShortcutHelper {
    @DrawableRes
    fun iconResForTab(tab: AppTab): Int = when (tab) {
        AppTab.MESSAGES -> R.drawable.ic_shortcut_messages
        AppTab.FAVORITES -> R.drawable.ic_shortcut_favorites
        AppTab.RECENTS -> R.drawable.ic_shortcut_recents
        AppTab.CONTACTS -> R.drawable.ic_shortcut_contacts
        AppTab.KEYPAD -> R.mipmap.ic_launcher_round
        AppTab.TOOLS -> R.drawable.ic_shortcut_tools
        AppTab.SETTINGS -> R.drawable.ic_shortcut_settings
    }

    private fun buildShortcutIcon(context: Context, @DrawableRes resId: Int): IconCompat {
        if (resId == R.mipmap.ic_launcher_round) {
            return IconCompat.createWithResource(context, resId)
        }
        val drawable = ContextCompat.getDrawable(context, resId)
            ?: return IconCompat.createWithResource(context, resId)
        val sizePx = 192
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return IconCompat.createWithBitmap(bitmap)
    }

    fun pinTabShortcut(context: Context, tab: AppTab): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlHatefWidgetProvider.EXTRA_START_TARGET, tab.name)
        }
        val icon = buildShortcutIcon(context, iconResForTab(tab))
        val shortcut = ShortcutInfoCompat.Builder(context, "tab_shortcut_${tab.name.lowercase()}")
            .setShortLabel(tab.labelAr)
            .setLongLabel("الهاتف — ${tab.labelAr}")
            .setIcon(icon)
            .setIntent(launchIntent)
            .build()
        return runCatching {
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        }.getOrDefault(false)
    }
}
