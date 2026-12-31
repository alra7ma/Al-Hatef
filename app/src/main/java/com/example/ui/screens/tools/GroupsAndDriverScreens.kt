package com.example.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.data.local.CallScriptEntity
import com.example.data.local.CustomGroupEntity
import com.example.data.model.ContactEntry
import com.example.ui.components.ContactAvatar
import com.example.ui.components.SectionHeaderRow
import com.example.ui.screens.ToolsSubScreenScaffold
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.ui.theme.WhatsAppGreen

@Composable
fun GroupsAndScriptsScreen(
    groups: List<CustomGroupEntity>,
    scripts: List<CallScriptEntity>,
    contacts: List<ContactEntry>,
    onAddGroup: (String, String, Int) -> Unit,
    onDeleteGroup: (Long) -> Unit,
    onAddScript: (String, String, String) -> Unit,
    onDeleteScript: (Long) -> Unit,
    onGroupSms: (List<String>) -> Unit,
    onShareScript: (String) -> Unit,
    onBack: () -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = groups, 1 = call scripts
    var groupName by remember { mutableStateOf("") }
    var groupSim by remember { mutableIntStateOf(0) }
    var groupColor by remember { mutableStateOf("#EE8164") }

    var scriptTitle by remember { mutableStateOf("") }
    var scriptBody by remember { mutableStateOf("") }
    var scriptCat by remember { mutableStateOf("مبيعات") }

    val colorChoices = listOf("#EE8164", "#2E9A62", "#3976C9", "#D4801E", "#7B5AC4", "#EE6C8A")

    ToolsSubScreenScaffold(title = "المجموعات ونصوص المكالمات", onBack = onBack) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("المجموعات (${groups.size})") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("نصوص المحادثة (${scripts.size})") })
            }

            if (mode == 0) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    item {
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إنشاء مجموعة مخصصة جديدة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = groupName, onValueChange = { groupName = it }, label = { Text("اسم المجموعة (مثال: الموردون)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0 to "أي شريحة", 1 to "SIM 1", 2 to "SIM 2").forEach { (s, label) ->
                                        FilterChip(selected = groupSim == s, onClick = { groupSim = s }, label = { Text(label) })
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    items(colorChoices, key = { it }) { hex ->
                                        val c = Color(hex.toColorInt())
                                        val isSelected = groupColor == hex
                                        Surface(
                                            onClick = { groupColor = hex },
                                            shape = CircleShape,
                                            color = Color.Transparent,
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = c,
                                                    modifier = Modifier.size(if (isSelected) 34.dp else 28.dp),
                                                ) {}
                                            }
                                        }
                                    }
                                }
                                Button(
                                    enabled = groupName.isNotBlank(),
                                    onClick = {
                                        onAddGroup(groupName, groupColor, groupSim)
                                        groupName = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("حفظ المجموعة")
                                }
                            }
                        }
                    }

                    item { SectionHeaderRow("المجموعات المخصصة (${groups.size})") }
                    items(groups, key = { it.id }) { g ->
                        val members = contacts.filter { it.customTag == g.name }
                        val tint = runCatching { Color(g.colorHex.toColorInt()) }.getOrDefault(SalmonPrimary)
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(shape = CircleShape, color = tint.copy(alpha = 0.2f), modifier = Modifier.size(42.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Group, contentDescription = null, tint = tint)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(g.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${members.size} عضو" + if (g.preferredSim in 1..2) " • SIM ${g.preferredSim}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (members.isNotEmpty()) {
                                    IconButton(onClick = { onGroupSms(members.map { it.primaryNumber }) }) {
                                        Icon(Icons.Default.Sms, contentDescription = "رسالة جماعية", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                IconButton(onClick = { onDeleteGroup(g.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف")
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    item {
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إضافة نص محادثة (Call Script)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = scriptTitle, onValueChange = { scriptTitle = it }, label = { Text("العنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = scriptBody, onValueChange = { scriptBody = it }, label = { Text("نقاط المحادثة التي تظهر أثناء المكالمة") }, modifier = Modifier.fillMaxWidth())
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf("مبيعات", "دعم فني", "تنظيم", "متابعة"), key = { it }) { cat ->
                                        FilterChip(selected = scriptCat == cat, onClick = { scriptCat = cat }, label = { Text(cat) })
                                    }
                                }
                                Button(
                                    enabled = scriptTitle.isNotBlank() && scriptBody.isNotBlank(),
                                    onClick = {
                                        onAddScript(scriptTitle, scriptBody, scriptCat)
                                        scriptTitle = ""; scriptBody = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text("حفظ النص") }
                            }
                        }
                    }

                    items(scripts, key = { it.id }) { sc ->
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(sc.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    OutlinedButton(onClick = { onShareScript(sc.body) }) { Text("مشاركة") }
                                    IconButton(onClick = { onDeleteScript(sc.id) }) { Icon(Icons.Default.Delete, contentDescription = "حذف") }
                                }
                                Text(sc.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DriverModePanel(
    favorites: List<ContactEntry>,
    onCall: (String) -> Unit,
    onWhatsApp: (String) -> Unit,
    onExitDriverMode: () -> Unit,
    onBack: () -> Unit,
) {
    ToolsSubScreenScaffold(
        title = "وضع القيادة الآمن",
        onBack = onBack,
        trailing = {
            OutlinedButton(onClick = onExitDriverMode) { Text("إنهاء") }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(36.dp))
                    Column {
                        Text("أزرار كبيرة لتقليل التشتيت", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("اضغط على الاسم للاتصال الفوري أو واتساب", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                items(favorites.take(8), key = { it.id }) { c ->
                    Card(
                        onClick = { onCall(c.primaryNumber) },
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 16.dp, bottom = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ContactAvatar(c.displayName, c.photoUri, size = 56.dp, isStarred = true)
                            Text(
                                c.displayName,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = { onWhatsApp(c.primaryNumber) },
                                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    modifier = Modifier.height(52.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "واتساب")
                                }
                                Button(
                                    onClick = { onCall(c.primaryNumber) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CallIncomingGreen),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    modifier = Modifier.height(52.dp),
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = "اتصال")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
