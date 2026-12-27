package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppShortcutItem
import com.example.data.model.CuratedIconKey
import com.example.data.model.CustomIconConfig
import com.example.data.model.HomeGridItem
import com.example.data.model.HomeSlotType
import com.example.data.model.InstalledApp
import com.example.data.prefs.LauncherSettings
import com.example.ui.components.SquircleAppIcon
import com.example.ui.components.glassSurface
import com.example.ui.theme.LocalOsGlassColors
import com.example.ui.theme.SignalRed
import com.example.ui.theme.TitaniumBlue

@Composable
fun IconContextMenuOverlay(
    slot: HomeGridItem?,
    app: InstalledApp?,
    shortcuts: List<AppShortcutItem>,
    isInDock: Boolean,
    totalPages: Int,
    onDismiss: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onCustomizeIcon: (InstalledApp) -> Unit,
    onToggleDock: (InstalledApp, Boolean) -> Unit,
    onCreateFolder: (HomeGridItem, String) -> Unit,
    onMoveStep: (String, Int) -> Unit,
    onMoveToPage: (String, Int) -> Unit,
    onEditHome: () -> Unit,
    onRemoveFromHome: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
) {
    if (slot == null) return
    val glass = LocalOsGlassColors.current
    val defaultFolderName = stringResource(R.string.folder_default_name)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.scrim)
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .glassSurface(shape = RoundedCornerShape(26.dp), strong = true)
                .clickable(enabled = false) {}
                .padding(vertical = 8.dp),
        ) {
            if (app != null) {
                Text(
                    text = app.label,
                    color = glass.textOnGlass,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
                HorizontalDivider(color = glass.border)
            }

            // Real Android App Shortcuts (when LauncherApps has shortcut host permission)
            shortcuts.forEach { sc ->
                ContextRow(
                    icon = Icons.Rounded.Bolt,
                    label = sc.shortLabel,
                    tint = TitaniumBlue,
                    onClick = { onLaunchShortcut(sc) },
                )
            }
            if (shortcuts.isNotEmpty()) {
                HorizontalDivider(color = glass.border)
            }

            // Quick reorder buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SmallActionChip(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    label = stringResource(R.string.move_left),
                    onClick = { onMoveStep(slot.id, -1) },
                    modifier = Modifier.weight(1f),
                )
                SmallActionChip(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    label = stringResource(R.string.move_right),
                    onClick = { onMoveStep(slot.id, 1) },
                    modifier = Modifier.weight(1f),
                )
            }

            if (slot.type == HomeSlotType.APP && !slot.isDock) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (slot.page > 0) {
                        SmallActionChip(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            label = stringResource(R.string.move_page_prev),
                            onClick = { onMoveToPage(slot.id, slot.page - 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    SmallActionChip(
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        label = stringResource(R.string.move_page_next),
                        onClick = { onMoveToPage(slot.id, (slot.page + 1).coerceAtMost(totalPages)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            HorizontalDivider(color = glass.border, modifier = Modifier.padding(top = 4.dp))

            if (app != null && slot.type == HomeSlotType.APP) {
                ContextRow(
                    icon = Icons.Rounded.Edit,
                    label = stringResource(R.string.action_rename_icon),
                    onClick = { onCustomizeIcon(app) },
                )
                ContextRow(
                    icon = Icons.Rounded.Dock,
                    label = if (isInDock) stringResource(R.string.action_remove_dock) else stringResource(R.string.action_add_dock),
                    onClick = { onToggleDock(app, isInDock) },
                )
                if (!slot.isDock) {
                    ContextRow(
                        icon = Icons.Rounded.CreateNewFolder,
                        label = stringResource(R.string.action_new_folder),
                        onClick = { onCreateFolder(slot, defaultFolderName) },
                    )
                }
            }

            ContextRow(
                icon = Icons.Rounded.Tune,
                label = stringResource(R.string.action_edit_home),
                onClick = {
                    onDismiss()
                    onEditHome()
                },
            )

            ContextRow(
                icon = Icons.Rounded.RemoveCircleOutline,
                label = stringResource(R.string.action_remove_home),
                onClick = { onRemoveFromHome(slot.id) },
            )

            if (app != null) {
                HorizontalDivider(color = glass.border)
                ContextRow(
                    icon = Icons.Rounded.Info,
                    label = stringResource(R.string.action_app_info),
                    onClick = { onAppInfo(app.packageName) },
                )
                ContextRow(
                    icon = Icons.Rounded.Delete,
                    label = stringResource(R.string.action_uninstall),
                    tint = SignalRed,
                    onClick = { onUninstall(app.packageName) },
                )
            }
        }
    }
}

@Composable
private fun ContextRow(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    val glass = LocalOsGlassColors.current
    val resolvedTint = tint ?: glass.textOnGlass
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = resolvedTint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = resolvedTint, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SmallActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalOsGlassColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(glass.glassSoft)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = glass.textOnGlass, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = glass.textOnGlass, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
fun CustomizeIconDialog(
    app: InstalledApp?,
    existingConfig: CustomIconConfig?,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onSave: (String, String?, CuratedIconKey) -> Unit,
) {
    if (app == null) return
    var labelDraft by remember(app.packageName) { mutableStateOf(existingConfig?.customLabel ?: app.label) }
    var selectedKey by remember(app.packageName) { mutableStateOf(existingConfig?.iconKey ?: CuratedIconKey.AUTO) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_rename_icon)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SquircleAppIcon(
                        app = app,
                        overrideKey = selectedKey,
                        styleMode = settings.iconStyleMode,
                        tintColor = Color(settings.iconTintColorArgb),
                        cornerFraction = settings.iconCornerFraction,
                        size = 72.dp,
                    )
                }
                OutlinedTextField(
                    value = labelDraft,
                    onValueChange = { labelDraft = it },
                    label = { Text(stringResource(R.string.custom_label_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.icon_pack_override),
                    style = MaterialTheme.typography.labelLarge,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(CuratedIconKey.entries) { key ->
                        val isSelected = selectedKey == key
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) TitaniumBlue.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable { selectedKey = key }
                                .padding(6.dp),
                        ) {
                            SquircleAppIcon(
                                app = app,
                                overrideKey = key,
                                styleMode = settings.iconStyleMode,
                                tintColor = Color(settings.iconTintColorArgb),
                                cornerFraction = settings.iconCornerFraction,
                                size = 48.dp,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = key.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) TitaniumBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(app.packageName, labelDraft, selectedKey) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
