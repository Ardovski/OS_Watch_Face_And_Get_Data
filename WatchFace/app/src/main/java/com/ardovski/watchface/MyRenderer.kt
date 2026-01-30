package com.ardovski.watchface

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.util.Log
import android.view.SurfaceHolder
import androidx.wear.watchface.CanvasType
import androidx.wear.watchface.Renderer
import androidx.wear.watchface.WatchState
import androidx.wear.watchface.style.CurrentUserStyleRepository
import java.io.File
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class MyRenderer(
    private val context: Context,
    surfaceHolder: SurfaceHolder,
    watchState: WatchState,
    currentUserStyleRepository: CurrentUserStyleRepository
) : Renderer.CanvasRenderer(
    surfaceHolder,
    currentUserStyleRepository,
    watchState,
    CanvasType.HARDWARE,
    16L
) {
    private val TAG = "MyRenderer"

    private val timePaint = Paint().apply {
        color = Color.WHITE
        textSize = 80f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
        isFakeBoldText = true
    }

    private val datePaint = Paint().apply {
        color = Color.LTGRAY
        textSize = 28f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private val customTextPaint = Paint().apply {
        color = Color.CYAN
        textSize = 32f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private var backgroundBitmap: Bitmap? = null
    private var scaledBackground: Bitmap? = null
    private var customText: String = "No Data"

    private val prefs: SharedPreferences = context.getSharedPreferences("watch_face_prefs", Context.MODE_PRIVATE)

    init {
        Log.d(TAG, "MyRenderer initialized")
        updateData()
        loadBackground()
    }
    
    private var lastImageTimestamp: Long = 0

    private fun updateData() {
        customText = prefs.getString("custom_text", "No Data") ?: "No Data"
        val color = prefs.getInt("custom_color", Color.CYAN)
        customTextPaint.color = color
        
        val newImageTimestamp = prefs.getLong("image_timestamp", 0)
        if (newImageTimestamp != lastImageTimestamp) {
            lastImageTimestamp = newImageTimestamp
            loadBackground()
        }
        
        Log.d(TAG, "Data updated: text=$customText, color=$color, imgTs=$newImageTimestamp")
    }
    
    private fun loadBackground() {
        val file = File(context.filesDir, "background.png")
        if (file.exists()) {
            try {
                backgroundBitmap = BitmapFactory.decodeFile(file.absolutePath)
                scaledBackground = null // Reset scaled version
                Log.d(TAG, "Background loaded from file")
            } catch (e: Exception) {
                Log.e(TAG, "Error loading background", e)
            }
        }
    }

    override fun render(canvas: Canvas, bounds: Rect, zonedDateTime: ZonedDateTime) {
        val centerX = bounds.centerX().toFloat()
        val centerY = bounds.centerY().toFloat()

        // Draw Background
        if (backgroundBitmap != null) {
            if (scaledBackground == null || scaledBackground?.width != bounds.width()) {
                scaledBackground = Bitmap.createScaledBitmap(backgroundBitmap!!, bounds.width(), bounds.height(), true)
            }
            canvas.drawBitmap(scaledBackground!!, 0f, 0f, null)
        } else {
            // Dark gradient background
            canvas.drawColor(Color.parseColor("#1a1a2e"))
        }

        // Draw Time (Center)
        val timeText = zonedDateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        canvas.drawText(timeText, centerX, centerY - 10f, timePaint)

        // Draw Date (Below time)
        val dateText = zonedDateTime.format(DateTimeFormatter.ofPattern("EEE, dd MMM"))
        canvas.drawText(dateText, centerX, centerY + 40f, datePaint)

        // Draw Custom Text (Bottom)
        canvas.drawText(customText, centerX, bounds.height() - 40f, customTextPaint)

        // Reload data periodically (simple approach)
        updateData()
    }

    override fun renderHighlightLayer(canvas: Canvas, bounds: Rect, zonedDateTime: ZonedDateTime) {
        // Not used
    }
}
