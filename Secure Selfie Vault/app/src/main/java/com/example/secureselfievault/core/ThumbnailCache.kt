package com.example.secureselfievault.core

import android.graphics.Bitmap
import android.util.LruCache

/**
 * In-memory LRU cache for decrypted thumbnails.
 * Uses 1/8 of available heap — avoids re-decrypting on every scroll.
 */
object ThumbnailCache {
    private val maxMemory = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSize = maxMemory / 8

    private val cache = object : LruCache<String, Bitmap>(cacheSize) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }

    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bitmap: Bitmap) = cache.put(key, bitmap)
    fun remove(key: String) = cache.remove(key)
    fun clear() = cache.evictAll()
}
