package com.example.ui.components

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.LocalOsGlassColors

@Composable
fun AndroidWidgetHostCard(
    appWidgetId: Int,
    appWidgetHost: AppWidgetHost?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val glass = LocalOsGlassColors.current
    val info = runCatching {
        AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)
    }.getOrNull()

    Box(
        modifier = modifier
            .glassSurface(shape = RoundedCornerShape(24.dp), fillAlpha = 0.28f),
        contentAlignment = Alignment.Center,
    ) {
        if (appWidgetHost != null && info != null) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                factory = { ctx ->
                    val container = FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                    runCatching {
                        val hostView = appWidgetHost.createView(ctx, appWidgetId, info)
                        hostView.setAppWidget(appWidgetId, info)
                        container.addView(
                            hostView,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT,
                            ),
                        )
                    }
                    container
                },
            )
        } else {
            Text(
                text = "Widget #$appWidgetId",
                color = glass.mutedOnGlass,
            )
        }
    }
}
