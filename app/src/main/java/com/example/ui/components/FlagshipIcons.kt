package com.example.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.model.CuratedIconKey
import com.example.data.model.InstalledApp
import com.example.data.prefs.IconStyleMode

private data class CuratedSpec(
    val icon: ImageVector,
    val gradient: List<Color>,
    val iconTint: Color = Color.White,
)

private fun curatedSpecFor(key: CuratedIconKey): CuratedSpec? = when (key) {
    CuratedIconKey.AUTO -> null
    CuratedIconKey.PHONE -> CuratedSpec(Icons.Rounded.Call, listOf(Color(0xFF39D964), Color(0xFF17B24B)))
    CuratedIconKey.MESSAGES -> CuratedSpec(Icons.Rounded.ChatBubble, listOf(Color(0xFF56E277), Color(0xFF1FB84D)))
    CuratedIconKey.CAMERA -> CuratedSpec(Icons.Rounded.CameraAlt, listOf(Color(0xFF474E5A), Color(0xFF1C1F26)))
    CuratedIconKey.PHOTOS -> CuratedSpec(Icons.Rounded.PhotoLibrary, listOf(Color(0xFFFF7A59), Color(0xFF9B5DE5), Color(0xFF00BBF9)))
    CuratedIconKey.SETTINGS -> CuratedSpec(Icons.Rounded.Settings, listOf(Color(0xFF7B8596), Color(0xFF424A59)))
    CuratedIconKey.CLOCK -> CuratedSpec(Icons.Rounded.Schedule, listOf(Color(0xFF1D2230), Color(0xFF0C0F17)))
    CuratedIconKey.CALENDAR -> CuratedSpec(Icons.Rounded.CalendarMonth, listOf(Color(0xFFFF5E57), Color(0xFFD63031)))
    CuratedIconKey.WEATHER -> CuratedSpec(Icons.Rounded.Cloud, listOf(Color(0xFF4FACFE), Color(0xFF0072FF)))
    CuratedIconKey.MAPS -> CuratedSpec(Icons.Rounded.Map, listOf(Color(0xFF28C76F), Color(0xFF2E7CF6)))
    CuratedIconKey.MUSIC -> CuratedSpec(Icons.Rounded.MusicNote, listOf(Color(0xFFFF4D6D), Color(0xFFC9184A)))
    CuratedIconKey.FILES -> CuratedSpec(Icons.Rounded.Folder, listOf(Color(0xFF4DA6FF), Color(0xFF0066CC)))
    CuratedIconKey.CALCULATOR -> CuratedSpec(Icons.Rounded.Calculate, listOf(Color(0xFF2E3138), Color(0xFF15171C)), Color(0xFFFF9F0A))
    CuratedIconKey.BROWSER -> CuratedSpec(Icons.Rounded.Public, listOf(Color(0xFF38BDF8), Color(0xFF2563EB)))
    CuratedIconKey.NOTES -> CuratedSpec(Icons.Rounded.EditNote, listOf(Color(0xFFFFD166), Color(0xFFF59E0B)), Color(0xFF2D2209))
    CuratedIconKey.CONTACTS -> CuratedSpec(Icons.Rounded.Contacts, listOf(Color(0xFF8C7A6B), Color(0xFF5D5045)))
}

/**
 * Renders an app icon inside a unified squircle container with original flagship-inspired
 * vector styles or the app's real launcher icon, supporting Standard, Dark, and Tinted modes.
 */
@Composable
fun SquircleAppIcon(
    app: InstalledApp,
    overrideKey: CuratedIconKey = CuratedIconKey.AUTO,
    styleMode: IconStyleMode = IconStyleMode.STANDARD,
    tintColor: Color = Color(0xFF2E7CF6),
    cornerFraction: Float = 0.24f,
    size: Dp = 58.dp,
    badgeCount: Int = 0,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = (cornerFraction * 100f).toInt().coerceIn(14, 38))
    val resolvedKey = when {
        overrideKey != CuratedIconKey.AUTO -> overrideKey
        app.suggestedCuratedIcon != CuratedIconKey.AUTO -> app.suggestedCuratedIcon
        else -> CuratedIconKey.AUTO
    }
    val spec = curatedSpecFor(resolvedKey)

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(elevation = 6.dp, shape = shape, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.35f))
                .clip(shape)
                .then(
                    when (styleMode) {
                        IconStyleMode.DARK -> Modifier
                            .background(Brush.verticalGradient(listOf(Color(0xFF202636), Color(0xFF0E121B))))
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), shape)
                        IconStyleMode.TINTED -> Modifier
                            .background(Brush.verticalGradient(listOf(Color(0xFF1A1F2B), Color(0xFF0E1118))))
                            .border(0.9.dp, tintColor.copy(alpha = 0.45f), shape)
                        IconStyleMode.STANDARD -> Modifier
                            .border(0.6.dp, Color.White.copy(alpha = 0.18f), shape)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (spec != null) {
                val bgBrush = when (styleMode) {
                    IconStyleMode.STANDARD -> Brush.linearGradient(spec.gradient)
                    IconStyleMode.DARK -> Brush.verticalGradient(listOf(Color(0xFF242A3A), Color(0xFF121620)))
                    IconStyleMode.TINTED -> Brush.verticalGradient(
                        listOf(tintColor.copy(alpha = 0.32f), tintColor.copy(alpha = 0.12f)),
                    )
                }
                val fgTint = when (styleMode) {
                    IconStyleMode.STANDARD -> spec.iconTint
                    IconStyleMode.DARK -> spec.gradient.first()
                    IconStyleMode.TINTED -> tintColor
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bgBrush),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = app.label,
                        tint = fgTint,
                        modifier = Modifier.size(size * 0.54f),
                    )
                }
            } else {
                RealDrawableIcon(
                    drawable = app.icon,
                    contentDescription = app.label,
                    styleMode = styleMode,
                    tintColor = tintColor,
                )
            }
        }

        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(1.dp)
                    .size(20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFF3B30))
                    .border(1.2.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun RealDrawableIcon(
    drawable: Drawable?,
    contentDescription: String,
    styleMode: IconStyleMode = IconStyleMode.STANDARD,
    tintColor: Color = Color(0xFF2E7CF6),
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(drawable) {
        runCatching { drawable?.toBitmap(144, 144)?.asImageBitmap() }.getOrNull()
    }
    if (bitmap != null) {
        val colorFilter = when (styleMode) {
            IconStyleMode.STANDARD -> null
            IconStyleMode.DARK -> ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(0.75f) },
            )
            IconStyleMode.TINTED -> ColorFilter.tint(tintColor, androidx.compose.ui.graphics.BlendMode.SrcAtop)
        }
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = modifier.fillMaxSize(),
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF263148)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}
