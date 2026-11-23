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
                    // Tight 10% memory cache cap for smooth low-RAM phone performance
                    .maxSizePercent(0.10)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "vrag_art_cache"))
                    .maxSizeBytes(20L * 1024L * 1024L)
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .crossfade(false)
            .allowHardware(true)
            .respectCacheHeaders(false)
            .build()
    }
}
