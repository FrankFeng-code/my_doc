package com.example.mediathememanager.ui.components

import android.net.Uri
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SystemThumbnailImage(
    imageUri: Uri,
    targetSize: Size = Size(512, 512) // 列表最优尺寸
) {
    val context = LocalContext.current
    var thumbnailBitmap by remember {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }

    // 关键：LaunchedEffect + 后台 IO 线程加载
    LaunchedEffect(imageUri) {
        // 👇 这句是核心：强制切到 后台 IO 线程 执行
        withContext(Dispatchers.IO) {
            try {
                // 这行现在运行在 后台线程，绝对不卡UI
                val bitmap = context.contentResolver.loadThumbnail(
                    imageUri,
                    targetSize,
                    null
                )

                // 加载完成后，切回主线程更新 UI
                withContext(Dispatchers.Main) {
                    thumbnailBitmap = bitmap
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // 显示图片（主线程安全）
    thumbnailBitmap?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth()
        )
    }
}