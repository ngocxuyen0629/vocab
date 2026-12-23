package com.uit.vocabbuilder.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uit.vocabbuilder.R
import com.uit.vocabbuilder.domain.Speaker
import com.uit.vocabbuilder.domain.settings.Accent
import com.uit.vocabbuilder.domain.settings.AppSettings
import com.uit.vocabbuilder.domain.settings.SpeechSpeed
import com.uit.vocabbuilder.domain.settings.ThemeMode
import com.uit.vocabbuilder.reminder.ReminderNotifier
import com.uit.vocabbuilder.ui.common.AppIcons
import com.uit.vocabbuilder.ui.common.KitHeader
import com.uit.vocabbuilder.ui.common.PillButton
import com.uit.vocabbuilder.ui.common.SectionLabel
import com.uit.vocabbuilder.ui.common.SoftCard
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme
import java.util.Locale

private const val SAMPLE = "Hello, nice to meet you."

@Composable
fun SettingsScreen(vm: SettingsViewModel, backupVm: BackupViewModel, speaker: Speaker, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var canNotify by remember { mutableStateOf(ReminderNotifier.canNotify(context)) }
    // Người dùng có thể vừa bật thông báo trong Cài đặt hệ thống rồi quay lại.
    LifecycleResumeEffect(Unit) {
        canNotify = ReminderNotifier.canNotify(context)
        onPauseOrDispose { }
    }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        canNotify = ReminderNotifier.canNotify(context)
    }
    SettingsScreenContent(
        settings = settings,
        canNotify = canNotify,
        onBack = onBack,
        onAccent = vm::setAccent,
        onSpeed = vm::setSpeed,
        onTrySpeech = { speaker.speak(SAMPLE) },
        onTheme = vm::setTheme,
        onReminder = { enabled ->
            vm.setReminderEnabled(enabled)
            if (enabled && !canNotify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onReminderTime = vm::setReminderTime,
        onOpenNotificationSettings = {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            } else {
                Intent(Settings.ACTION_SETTINGS)
            }
            context.startActivity(intent)
        },
        backup = { BackupSection(backupVm) },
    )
}

@Composable
fun SettingsScreenContent(
    settings: AppSettings,
    canNotify: Boolean,
    onBack: () -> Unit,
    onAccent: (Accent) -> Unit,
    onSpeed: (SpeechSpeed) -> Unit,
    onTrySpeech: () -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onReminder: (Boolean) -> Unit,
    onReminderTime: (hour: Int, minute: Int) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    backup: @Composable () -> Unit = {},
) {
    var pickTime by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        KitHeader(
            title = stringResource(R.string.settings_title),
            onBack = onBack,
            backDescription = stringResource(R.string.detail_back),
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel(stringResource(R.string.settings_voice))
            SoftCard(Modifier.fillMaxWidth()) {
                Choices(stringResource(R.string.settings_accent), Accent.entries, settings.accent, { it.labelRes }, onAccent)
                Choices(stringResource(R.string.settings_speed), SpeechSpeed.entries, settings.speed, { it.labelRes }, onSpeed)
                PillButton(
                    stringResource(R.string.settings_try_voice),
                    onClick = onTrySpeech,
                    outlined = true,
                    height = 48.dp,
                    icon = AppIcons.VolumeUp,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }

            SectionLabel(stringResource(R.string.settings_appearance), Modifier.padding(top = 8.dp))
            SoftCard(Modifier.fillMaxWidth()) {
                Choices(null, ThemeMode.entries, settings.theme, { it.labelRes }, onTheme)
            }

            SectionLabel(stringResource(R.string.settings_reminder), Modifier.padding(top = 8.dp))
            SoftCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(settings.reminderEnabled, role = Role.Switch, onValueChange = onReminder),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.settings_reminder_enabled), Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = settings.reminderEnabled, onCheckedChange = null)
                }
                if (settings.reminderEnabled) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { pickTime = true },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.settings_reminder_time), Modifier.weight(1f))
                        Text(
                            String.format(Locale.ROOT, "%02d:%02d", settings.reminderHour, settings.reminderMinute),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (!canNotify) {
                        Text(
                            stringResource(R.string.settings_notifications_blocked),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = onOpenNotificationSettings) {
                            Text(stringResource(R.string.settings_open_notifications))
                        }
                    }
                }
            }
            backup()
        }
    }
    if (pickTime) {
        ReminderTimeDialog(
            hour = settings.reminderHour,
            minute = settings.reminderMinute,
            onDismiss = { pickTime = false },
            onPick = { hour, minute ->
                onReminderTime(hour, minute)
                pickTime = false
            },
        )
    }
}

/** Nhóm lựa chọn chỉ chọn được một; cả dòng bấm được. */
@Composable
internal fun <T> Choices(title: String?, options: List<T>, selected: T, label: (T) -> Int, onSelect: (T) -> Unit) {
    if (title != null) {
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
    }
    Column(Modifier.selectableGroup()) {
        options.forEach { option ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(option == selected, role = Role.RadioButton) { onSelect(option) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = option == selected, onClick = null)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(label(option)))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(hour: Int, minute: Int, onDismiss: () -> Unit, onPick: (Int, Int) -> Unit) {
    val state = rememberTimePickerState(hour, minute, is24Hour = DateFormat.is24HourFormat(LocalContext.current))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reminder_time)) },
        text = {
            // Máy nằm ngang / màn thấp: mặt đồng hồ cao hơn hộp thoại nên phải cuộn được.
            Column(Modifier.verticalScroll(rememberScrollState())) { TimePicker(state) }
        },
        confirmButton = {
            TextButton(onClick = { onPick(state.hour, state.minute) }) { Text(stringResource(R.string.edit_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) } },
    )
}

private val Accent.labelRes: Int
    get() = when (this) {
        Accent.US -> R.string.settings_accent_us
        Accent.UK -> R.string.settings_accent_uk
    }

private val SpeechSpeed.labelRes: Int
    get() = when (this) {
        SpeechSpeed.SLOW -> R.string.settings_speed_slow
        SpeechSpeed.NORMAL -> R.string.settings_speed_normal
        SpeechSpeed.FAST -> R.string.settings_speed_fast
    }

private val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    }

@Preview(showBackground = true, heightDp = 1000)
@Composable
private fun SettingsPreview() {
    VocabBuilderTheme {
        SettingsScreenContent(AppSettings(), canNotify = false, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}) {
            BackupSectionContent(BackupUiState.Idle, {}, {}, {})
        }
    }
}
