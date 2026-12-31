package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.CallIncomingGreen
import com.example.util.TelecomHelper

private data class OnboardingPermSnapshot(
    val coreGranted: Boolean,
    val notificationsGranted: Boolean,
    val overlayGranted: Boolean,
    val writeSettingsGranted: Boolean,
    val batteryIgnored: Boolean,
)

private val onboardingCorePermissions = buildList {
    add(Manifest.permission.CALL_PHONE)
    add(Manifest.permission.READ_PHONE_STATE)
    add(Manifest.permission.READ_CALL_LOG)
    add(Manifest.permission.WRITE_CALL_LOG)
    add(Manifest.permission.READ_CONTACTS)
    add(Manifest.permission.WRITE_CONTACTS)
    add(Manifest.permission.READ_SMS)
    add(Manifest.permission.SEND_SMS)
    add(Manifest.permission.RECEIVE_SMS)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        add(Manifest.permission.ANSWER_PHONE_CALLS)
        add(Manifest.permission.READ_PHONE_NUMBERS)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS)
    }
}.toTypedArray()

private fun readPermSnapshot(context: Context): OnboardingPermSnapshot {
    val coreOk = listOf(
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.READ_CALL_LOG,
    ).all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true
    val overlayOk = Settings.canDrawOverlays(context)
    val writeSettingsOk = Settings.System.canWrite(context)
    val pm = context.getSystemService(PowerManager::class.java)
    val batteryOk = pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    return OnboardingPermSnapshot(
        coreGranted = coreOk,
        notificationsGranted = notifOk,
        overlayGranted = overlayOk,
        writeSettingsGranted = writeSettingsOk,
        batteryIgnored = batteryOk,
    )
}

@Composable
internal fun DefaultDialerRequiredStep(
    onConfirmedDefault: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val telecom = remember(context) { TelecomHelper(context) }
    var isDefault by remember { mutableStateOf(telecom.isDefaultDialer()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val nowDefault = telecom.isDefaultDialer()
        isDefault = nowDefault
        if (nowDefault) {
            onConfirmedDefault()
        } else {
            errorMsg = "يرجى اختيار «الهاتف» من القائمة لتعيينه كتطبيق الاتصال الافتراضي."
        }
    }

    LaunchedEffect(isDefault) {
        if (isDefault) onConfirmedDefault()
    }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowDefault = telecom.isDefaultDialer()
                isDefault = nowDefault
                if (nowDefault) onConfirmedDefault()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "خطوة مطلوبة",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "اجعل تطبيق الهاتف هو الافتراضي",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(104.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.PhoneInTalk,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(50.dp),
                        )
                    }
                }
                Text(
                    text = "حتى يتمكن التطبيق من استقبال وإجراء مكالماتك وإظهار شاشة المتصل وحمايتك من المكالمات المزعجة، يجب تعيينه كتطبيق الاتصال الافتراضي على جهازك.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                errorMsg?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        errorMsg = null
                        val intent = telecom.createRequestDefaultDialerIntent()
                        if (intent == null) {
                            errorMsg = "تعذر فتح نافذة اختيار التطبيق الافتراضي على هذا الجهاز."
                        } else {
                            runCatching { roleLauncher.launch(intent) }
                                .onFailure { errorMsg = "تعذر فتح نافذة اختيار التطبيق الافتراضي." }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_set_default_dialer_button"),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text(
                        text = "تعيين تطبيق الهاتف كافتراضي",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "لا يمكن المتابعة قبل إتمام هذه الخطوة لضمان عمل المكالمات بشكل صحيح.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun GentlePermissionsStep(
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val snap = remember(refreshTick) { readPermSnapshot(context) }

    val coreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refreshTick++
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshTick++
    }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    fun openSafe(intent: Intent) {
        val fallback = { runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { fallback() }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f), MaterialTheme.colorScheme.background))
        ).windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "بخطوات لطيفة، لنجهّز لك التطبيق",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "نطلب منك الأذونات التالية بلطف ليعمل التطبيق بكفاءة كاملة وبدون أي أخطاء، ويمكنك تفعيلها الآن أو لاحقاً من الإعدادات.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))

                PermissionGuideCard(
                    title = "الاتصال والأسماء والسجل والرسائل",
                    subtitle = "الأساسيات لعرض أسمائك وسجلك وإجراء المكالمات والرسائل",
                    icon = Icons.Outlined.Call,
                    granted = snap.coreGranted,
                    actionLabel = "السماح",
                    onClick = { runCatching { coreLauncher.launch(onboardingCorePermissions) } },
                )
                PermissionGuideCard(
                    title = "الإشعارات",
                    subtitle = "لتنبيهك بالمكالمات الواردة والفائتة والتذكيرات فوراً",
                    icon = Icons.Outlined.NotificationsActive,
                    granted = snap.notificationsGranted,
                    actionLabel = "تفعيل",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            runCatching { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                        } else {
                            openSafe(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
                        }
                    },
                )
                PermissionGuideCard(
                    title = "الظهور فوق التطبيقات الأخرى",
                    subtitle = "لإظهار شاشة المكالمة الواردة والمعاينة الحية العائمة",
                    icon = Icons.Outlined.Layers,
                    granted = snap.overlayGranted,
                    actionLabel = "فتح الإذن",
                    onClick = {
                        openSafe(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()))
                    },
                )
                PermissionGuideCard(
                    title = "تعديل إعدادات النظام",
                    subtitle = "لتغيير نغمة الرنين ونغمات الإشعارات وتخصيصها بسهولة",
                    icon = Icons.Outlined.SettingsSuggest,
                    granted = snap.writeSettingsGranted,
                    actionLabel = "فتح الإذن",
                    onClick = {
                        openSafe(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:${context.packageName}".toUri()))
                    },
                )
                PermissionGuideCard(
                    title = "البطارية والعمل في الخلفية",
                    subtitle = "لمنع النظام من إغلاق التطبيق أو تأخير الرنين عند وصول مكالمة",
                    icon = Icons.Outlined.BatteryChargingFull,
                    granted = snap.batteryIgnored,
                    actionLabel = "استثناء",
                    onClick = {
                        openSafe(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    },
                )
                PermissionGuideCard(
                    title = "العرض على شاشة القفل",
                    subtitle = "مفعّل تلقائياً؛ لبعض الهواتف (مثل فيفو أو شاومي) يُفضّل تفعيله من معلومات التطبيق",
                    icon = Icons.Outlined.LockOpen,
                    granted = false,
                    neutralStatusLabel = "مراجعة",
                    actionLabel = "الإعدادات",
                    onClick = {
                        openSafe(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
                    },
                )
                Spacer(Modifier.height(6.dp))
            }

            Button(
                onClick = onFinish,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_permissions_done_button"),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(
                    text = "متابعة إلى التطبيق",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun PermissionGuideCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    granted: Boolean,
    actionLabel: String,
    neutralStatusLabel: String? = null,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (granted) 1.dp else 0.75.dp,
            color = if (granted) CallIncomingGreen.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (granted) CallIncomingGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (granted) Icons.Outlined.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (granted) CallIncomingGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (granted) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CallIncomingGreen.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = "مفعّل",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CallIncomingGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onClick,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(neutralStatusLabel ?: actionLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
