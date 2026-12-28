package com.example.ui.viewmodel

import android.app.Application
import com.example.data.local.AlHatefDao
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
        val name = rawName.trim().replace(",", " ").replace("\r", " ").replace("\n", " ").trim()
        if (name.isBlank()) {
            onMessage("أدخل اسم الوسم أولاً")
            return
        }
        scope.launch {
            var added = false
            prefs.update { s ->
                added = false
                val cur = s.customTags()
                if (cur.any { it.equals(name, ignoreCase = true) }) s
                else {
                    added = true
                    s.copy(customTagsCsv = (cur + name).joinToString(","))
                }
            }
            onMessage(if (added) "تمت إضافة الوسم «$name»" else "هذا الوسم موجود بالفعل")
        }
    }

    fun renameCustomTag(oldName: String, rawNewName: String) {
        val newName = rawNewName.trim().replace(",", " ").replace("\r", " ").replace("\n", " ").trim()
        if (newName.isBlank()) {
            onMessage("اسم الوسم الجديد لا يمكن أن يكون فارغاً")
            return
        }
        scope.launch {
            var renamed = false
            prefs.update { s ->
                renamed = false
                val cur = s.customTags()
                if (oldName != newName && cur.any { it.equals(newName, ignoreCase = true) }) s
                else {
                    renamed = true
                    s.copy(customTagsCsv = cur.map { if (it == oldName) newName else it }.joinToString(","))
                }
            }
            if (!renamed) {
                onMessage("يوجد وسم آخر بهذا الاسم")
                return@launch
            }
            dao.renameTagInMeta(oldName, newName)
            dao.renameTagInLocal(oldName, newName)
            onTagRenamed(oldName, newName)
            onMessage("تم تعديل الوسم إلى «$newName»")
        }
    }

    fun deleteCustomTag(name: String) {
        scope.launch {
            dao.clearTagInMeta(name)
            dao.clearTagInLocal(name)
            prefs.update { s ->
                s.copy(customTagsCsv = s.customTags().filterNot { it == name }.joinToString(","))
            }
            onTagDeleted(name)
            onMessage("تم حذف الوسم «$name»")
        }
    }
}

