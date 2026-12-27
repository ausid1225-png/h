package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.data.prefs.WallpaperPreset

@Composable
fun WallpaperBackground(
    preset: WallpaperPreset,
    customWallpaperUri: String?,
    dimAlpha: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val isPreview = LocalInspectionMode.current
    val drawableRes = when (preset) {
        WallpaperPreset.TITANIUM_BLUE -> R.drawable.img_wall_titanium_blue_1798331890245
        WallpaperPreset.DESERT_GOLD -> R.drawable.img_wall_desert_gold_1798331890689
        WallpaperPreset.AURORA_GLASS -> R.drawable.img_wall_aurora_glass_1798331890435
        WallpaperPreset.FROST_LIGHT -> R.drawable.img_wall_frost_light_1798331890709
        WallpaperPreset.CUSTOM_PHOTO -> R.drawable.img_wall_titanium_blue_1798331890245
    }

    val model: Any = if (preset == WallpaperPreset.CUSTOM_PHOTO && !customWallpaperUri.isNullOrBlank()) {
        runCatching { Uri.parse(customWallpaperUri) }.getOrDefault(drawableRes)
    } else {
        drawableRes
    }

    Box(modifier = modifier.fillMaxSize()) {
        val previewPainter = if (isPreview) painterResource(drawableRes) else null
        AsyncImage(
            model = model,
            contentDescription = null,
            placeholder = previewPainter,
            error = painterResource(drawableRes),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle atmospheric legibility vignette at top and bottom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = if (preset == WallpaperPreset.FROST_LIGHT) 0.04f else 0.22f),
                        0.35f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1f to Color.Black.copy(alpha = if (preset == WallpaperPreset.FROST_LIGHT) 0.14f else 0.34f),
                    ),
                ),
        )

        if (dimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha.coerceIn(0f, 0.85f))),
            )
        }
    }
}

fun wallpaperPreviewRes(preset: WallpaperPreset): Int = when (preset) {
    WallpaperPreset.TITANIUM_BLUE -> R.drawable.img_wall_titanium_blue_1798331890245
    WallpaperPreset.DESERT_GOLD -> R.drawable.img_wall_desert_gold_1798331890689
    WallpaperPreset.AURORA_GLASS -> R.drawable.img_wall_aurora_glass_1798331890435
    WallpaperPreset.FROST_LIGHT -> R.drawable.img_wall_frost_light_1798331890709
    WallpaperPreset.CUSTOM_PHOTO -> R.drawable.img_wall_titanium_blue_1798331890245
}
