package com.example.miniban.ui

import android.graphics.Bitmap
import android.graphics.Color

fun Bitmap.whiteToAlpha(threshold: Int = 245): Bitmap {
    val src = if (config == Bitmap.Config.ARGB_8888 && isMutable) this else copy(Bitmap.Config.ARGB_8888, true)
    val w = src.width
    val h = src.height
    val pixels = IntArray(w * h)
    src.getPixels(pixels, 0, w, 0, 0, w, h)
    for (i in pixels.indices) {
        val c = pixels[i]
        val a = Color.alpha(c)
        val r = Color.red(c)
        val g = Color.green(c)
        val b = Color.blue(c)
        pixels[i] = if (a > 0 && r >= threshold && g >= threshold && b >= threshold) {
            Color.TRANSPARENT
        } else {
            Color.argb(a, r, g, b)
        }
    }
    src.setPixels(pixels, 0, w, 0, 0, w, h)
    return src
}

