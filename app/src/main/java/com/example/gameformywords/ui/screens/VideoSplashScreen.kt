package com.example.gameformywords.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.gameformywords.R

/**
 * A custom VideoView that ignores aspect ratio to fill the entire measure space.
 * This ensures the video stretches to fill the screen without black bars.
 */
class FullScreenVideoView(context: Context) : VideoView(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = getDefaultSize(0, widthMeasureSpec)
        val height = getDefaultSize(0, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }
}

@Composable
fun VideoSplashScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val videoUri = remember {
        Uri.parse("android.resource://${context.packageName}/${R.raw.gemini_generated_video_a2ced2b6}")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                FullScreenVideoView(ctx).apply {
                    setVideoURI(videoUri)
                    setOnCompletionListener {
                        onFinished()
                    }
                    setOnErrorListener { _, _, _ ->
                        onFinished()
                        true
                    }
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    start()
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        
        // Invisible overlay to catch click events for skipping the video
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable { onFinished() }
        )
    }
}
