package com.example.ui.viewmodel

import android.app.Application
import com.example.data.local.AlHatefDao
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.prefs.PreferencesManager
import com.example.system.TabShortcutHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class ViewModelTagsHelper(
    private val app: Application,
    private val scope: CoroutineScope,
    private val dao: AlHatefDao,
    private val prefs: PreferencesManager,
    private val currentSettings: () -> AppSettings,
    private val onMessage: (String) -> Unit,
    private val onTagRenamed: (oldName: String, newName: String) -> Unit,
    private val onTagDeleted: (name: String) -> Unit,
) {
    fun pinTabToHome(tab: AppTab) {
        val ok = TabShortcutHelper.pinTabShortcut(app, tab)
        onMessage(
            if (ok) "تم طلب تثبيت اختصار «${tab.labelAr}» على الشاشة الرئيسية"
            else "تعذر إنشاء الاختصار — تأكد من دعم الشاشة الرئيسية لذلك",
        )
    }

    fun addCustomTag(rawName: String) {
        val name = rawName.trim().replace(",", " ")
        if (name.isBlank()) {
            onMessage("أدخل اسم الوسم أولاً")
            return
        }
        val current = currentSettings().customTags()
        if (current.any { it.equals(name, ignoreCase = true) }) {
            onMessage("هذا الوسم موجود بالفعل")
            return
        }
        scope.launch {
            prefs.update { it.copy(customTagsCsv = (current + name).joinToString(",")) }
            onMessage("تمت إضافة الوسم «$name»")
        }
    }

    fun renameCustomTag(oldName: String, rawNewName: String) {
        val newName = rawNewName.trim().replace(",", " ")
        if (newName.isBlank()) {
            onMessage("اسم الوسم الجديد لا يمكن أن يكون فارغاً")
            return
        }
        val current = currentSettings().customTags()
        if (oldName != newName && current.any { it.equals(newName, ignoreCase = true) }) {
            onMessage("يوجد وسم آخر بهذا الاسم")
            return
        }
        val updated = current.map { if (it == oldName) newName else it }
        scope.launch {
            dao.renameTagInMeta(oldName, newName)
            dao.renameTagInLocal(oldName, newName)
            prefs.update { it.copy(customTagsCsv = updated.joinToString(",")) }
            onTagRenamed(oldName, newName)
            onMessage("تم تعديل الوسم إلى «$newName»")
        }
    }

    fun deleteCustomTag(name: String) {
        val updated = currentSettings().customTags().filterNot { it == name }
        scope.launch {
            dao.clearTagInMeta(name)
            dao.clearTagInLocal(name)
            prefs.update { it.copy(customTagsCsv = updated.joinToString(",")) }
            onTagDeleted(name)
            onMessage("تم حذف الوسم «$name»")
        }
    }
}
