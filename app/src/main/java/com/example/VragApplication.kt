package com.example

import android.app.Application
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import java.io.File

class VragApplication : Application(), ImageLoaderFactory {

    companion object {
        lateinit var diContainer: AppContainer
            private set
    }

    override fun onCreate() {
        super.onCreate()
        diContainer = DefaultAppContainer(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    // Cap memory cache at 15% of app heap to keep RAM footprint low
                    .maxSizePercent(0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "vrag_image_cache"))
                    .maxSizeBytes(40L * 1024L * 1024L) // 40 MB cap
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .crossfade(220)
            .respectCacheHeaders(false)
            .build()
    }
}
