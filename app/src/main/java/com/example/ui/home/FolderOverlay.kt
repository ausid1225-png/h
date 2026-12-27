package com.example.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CuratedIconKey
import com.example.data.model.CustomIconConfig
import com.example.data.model.FolderData
import com.example.data.model.InstalledApp
import com.example.data.prefs.LauncherSettings
import com.example.ui.components.SquircleAppIcon
import com.example.ui.components.glassSurface
import com.example.ui.components.motionSpring
import com.example.ui.theme.LocalOsGlassColors
import com.example.ui.theme.SignalRed

@Composable
fun FolderOverlay(
    folder: FolderData?,
    customIcons: Map<String, CustomIconConfig>,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onRemoveAppFromFolder: (String, InstalledApp) -> Unit,
    onDissolveFolder: (String) -> Unit,
) {
    val glass = LocalOsGlassColors.current
    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember(folder?.id) { mutableStateOf(folder?.name.orEmpty()) }

    LaunchedEffect(folder?.name) {
        if (folder != null && !editingName) nameDraft = folder.name
    }

    AnimatedVisibility(
        visible = folder != null,
        enter = fadeIn(motionSpring(settings.motionMode)),
        exit = fadeOut(motionSpring(settings.motionMode)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glass.scrim)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            if (folder != null) {
                AnimatedVisibility(
                    visible = true,
                    enter = scaleIn(initialScale = 0.85f, animationSpec = motionSpring(settings.motionMode)),
                    exit = scaleOut(targetScale = 0.85f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .clickable(enabled = false) {},
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Folder Title (inline editable)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (editingName) {
                                BasicTextField(
                                    value = nameDraft,
                                    onValueChange = { nameDraft = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                    ),
                                    cursorBrush = SolidColor(Color.White),
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .padding(horizontal = 8.dp),
                                )
                                TextButton(onClick = {
                                    onRenameFolder(folder.id, nameDraft)
                                    editingName = false
                                }) {
                                    Text(stringResource(R.string.save), color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text(
                                    text = folder.name,
                                    color = Color.White,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { editingName = true },
                                )
                                IconButton(onClick = { editingName = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename_folder_hint), tint = Color.White.copy(alpha = 0.8f))
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Glass folder grid container
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp, max = 390.dp)
                                .glassSurface(shape = RoundedCornerShape(36.dp), fillAlpha = if (glass.isDark) 0.68f else 0.86f)
                                .padding(20.dp),
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(folder.apps, key = { it.packageName }) { app ->
                                    val custom = customIcons[app.packageName]
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable { onLaunchApp(app) },
                                    ) {
                                        Box {
                                            SquircleAppIcon(
                                                app = app,
                                                overrideKey = custom?.iconKey ?: CuratedIconKey.AUTO,
                                                styleMode = settings.iconStyleMode,
                                                tintColor = Color(settings.iconTintColorArgb),
                                                cornerFraction = settings.iconCornerFraction,
                                                size = 62.dp,
                                            )
                                            IconButton(
                                                onClick = { onRemoveAppFromFolder(folder.id, app) },
                                                modifier = Modifier.align(Alignment.TopEnd),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.RemoveCircleOutline,
                                                    contentDescription = stringResource(R.string.action_remove_home),
                                                    tint = glass.mutedOnGlass,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = custom?.customLabel ?: app.label,
                                            color = glass.textOnGlass,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .glassSurface(shape = RoundedCornerShape(20.dp), fillAlpha = 0.72f)
                                    .clickable { onDissolveFolder(folder.id) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = SignalRed, modifier = Modifier.size(18.dp))
                                Text(stringResource(R.string.action_delete_folder), color = SignalRed, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
