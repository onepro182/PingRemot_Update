// SPDX-License-Identifier: GPL-3.0-only

@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.tellyscope.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.tellyscope.R
import app.tellyscope.adb.Tweak
import app.tellyscope.adb.Tweaks
import app.tellyscope.data.TvSettings
import app.tellyscope.data.TvTweaks
import app.tellyscope.data.resolve

/**
 * Whole-TV settings and housekeeping. The two switches land in History with Undo; clearing
 * caches says up front what it keeps; a screenshot asks where to save it first.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TweaksBlock(ui: DeviceUi, actions: DeviceActions) {
    val tweaks = ui.tweaks
    var askDns by rememberSaveable { mutableStateOf(false) }
    val dnsOn = tweaks?.dnsHost != null
    if (ui.busy in TWEAK_BUSY) LinearWavyProgressIndicator(Modifier.fillMaxWidth())
    val dnsOk = tweaks?.dnsSupported != false
    SwitchRow(
        Copy.DNS_TITLE.resolve(),
        if (dnsOk) Copy.dnsState(tweaks?.dnsHost).resolve() else Copy.DNS_TOO_OLD.resolve(),
        dnsOn,
        enabled = tweaks != null && dnsOk && ui.busy == null,
    ) { on ->
        if (on) askDns = true else actions.setDns(null)
    }
    val fast = tweaks?.animationScale == TvSettings.FAST
    if (fastAnimationsShown(tweaks)) {
        SwitchRow(Copy.ANIMATIONS_TITLE.resolve(), Copy.animationsState(tweaks?.animationScale).resolve(), fast, enabled = tweaks != null && ui.busy == null) {
            actions.setFastAnimations(it)
        }
    }
    val cachesOk = tweaks?.cachesSupported != false
    ButtonRow(
        Copy.CACHES_TITLE.resolve(),
        if (cachesOk) Copy.CACHES_TEXT.resolve() else Copy.CACHES_TOO_OLD.resolve(),
        Copy.CACHES_BUTTON.resolve(),
        enabled = cachesOk && ui.busy == null,
        actions.clearCaches,
    )
    ButtonRow(app.tellyscope.ui.theme.tr("Stop background apps", "Arrêter les apps en arrière-plan"), app.tellyscope.ui.theme.tr("Closes apps running in the background to free memory. They restart when you open them.", "Ferme les apps qui tournent en arrière-plan pour libérer la mémoire. Elles redémarrent quand vous les ouvrez."), app.tellyscope.ui.theme.tr("Stop now", "Arrêter"), enabled = ui.busy == null) {
        actions.quickTweak("am kill-all", app.tellyscope.ui.theme.tr("Background apps stopped", "Apps en arrière-plan arrêtées"))
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(app.tellyscope.ui.theme.tr("Sleep timer", "Minuterie de veille"), style = MaterialTheme.typography.bodyLarge)
        Text(app.tellyscope.ui.theme.tr("The TV box goes to sleep after this much time without use. Some boxes ignore it.", "Le boîtier se met en veille après ce temps sans utilisation. Certains boîtiers l'ignorent."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((label, ms) in listOf("15 min" to 900000L, "30 min" to 1800000L, "1 h" to 3600000L, app.tellyscope.ui.theme.tr("Never", "Jamais") to 2147483647L)) {
                FilledTonalButton(onClick = { actions.quickTweak("settings put system screen_off_timeout $ms", app.tellyscope.ui.theme.tr("Sleep timer: $label", "Veille : $label")) }, enabled = ui.busy == null) { Text(label) }
            }
        }
    }
    ButtonRow(Copy.SCREENSHOT_TITLE.resolve(), Copy.SCREENSHOT_TEXT.resolve(), Copy.SCREENSHOT_BUTTON.resolve(), enabled = ui.busy == null, actions.screenshot)
    if (askDns) DnsDialog(onDismiss = { askDns = false }) { host -> askDns = false; actions.setDns(host) }
}

/** On Fire OS the row shows only while it's on, left from an older version, so it can be turned off (#356). */
internal fun fastAnimationsShown(tweaks: TvTweaks?) = tweaks?.fireOs != true || tweaks.animationScale == TvSettings.FAST

@Composable
private fun SwitchRow(title: String, state: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    // The 3D disc leads each row, like the tab bar.
    // The whole row toggles, not just the thumb: a bigger target, read as one switch by TalkBack.
    Row(
        Modifier.fillMaxWidth().toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon3D(TabIcons.Tune, 36.dp, enabled = enabled)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(state, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun ButtonRow(title: String, text: String, button: String, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Icon3D(TabIcons.Tune, 36.dp, enabled = enabled)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FilledTonalButton(onClick = onClick, enabled = enabled) { Text(button) }
        }
    }
}

/** AdGuard is filled in; any other DoT hostname works too. */
@Composable
private fun DnsDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var host by rememberSaveable { mutableStateOf(TvSettings.ADGUARD) }
    val valid = Tweaks.isHostname(host.trim())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Copy.DNS_DIALOG.resolve()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(Copy.DNS_TEXT.resolve())
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text(Copy.DNS_FIELD.resolve()) },
                    singleLine = true,
                    isError = !valid,
                    supportingText = { if (!valid) Text(Copy.DNS_BAD.resolve()) },
                )
            }
        },
        confirmButton = { Button(onClick = { onConfirm(host.trim()) }, enabled = valid) { Text(Copy.DNS_CONFIRM.resolve()) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.screen_cancel)) } },
    )
}

/** [DeviceUi.busy] values that belong to this block. */
private val TWEAK_BUSY = Tweak.entries.map { it.name } + listOf(CLEARING, SCREENSHOT)
