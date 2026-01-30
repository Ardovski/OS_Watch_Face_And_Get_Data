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

import androidx.wear.watchface.ComplicationSlotsManager
import androidx.wear.watchface.complications.rendering.CanvasComplicationDrawable
import androidx.wear.watchface.complications.rendering.ComplicationDrawable

class MyRenderer(
    private val context: Context,
    surfaceHolder: SurfaceHolder,
    watchState: WatchState,
    private val complicationSlotsManager: ComplicationSlotsManager,
    private val userStyleRepo: CurrentUserStyleRepository,
    private val canvasComplicationDrawable: ComplicationDrawable
) : Renderer.CanvasRenderer(
    surfaceHolder,
    userStyleRepo,
    watchState,
    CanvasType.HARDWARE,
    16L
) {
    private val TAG = "MyRenderer"

    private var walletIcon: android.graphics.drawable.Drawable? = null
    private var chartIcon: android.graphics.drawable.Drawable? = null
    private var listIcon: android.graphics.drawable.Drawable? = null

    private var totalValue: String = "0.00"
    private var dailyPnl: String = "0.00"
    private var openPositions: String = "0"
    
    // Paints
    private val timePaint = Paint().apply {
        color = Color.WHITE
        textSize = 80f // Reduced from 90f to save space
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
        isFakeBoldText = true
        setShadowLayer(5f, 2f, 2f, Color.BLACK)
    }

    private val datePaint = Paint().apply {
        color = Color.LTGRAY
        textSize = 26f // Reduced from 30f
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
        setShadowLayer(3f, 1f, 1f, Color.BLACK)
    }
    
    private val dataLabelPaint = Paint().apply {
        color = Color.LTGRAY
        textSize = 22f // Reduced from 24f
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }

    private val dataValuePaint = Paint().apply {
        color = Color.WHITE
        textSize = 28f // Reduced from 34f to prevent cutoff
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
        isFakeBoldText = true
        setShadowLayer(3f, 1f, 1f, Color.BLACK)
    }

    private var backgroundBitmap: Bitmap? = null
    private var scaledBackground: Bitmap? = null
    private var lastImageTimestamp: Long = 0
    private val prefs: SharedPreferences = context.getSharedPreferences("watch_face_prefs", Context.MODE_PRIVATE)

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "total_value" || key == "daily_pnl" || key == "open_positions" || key == "image_timestamp") {
            Log.d(TAG, "SharedPrefs changed: $key -> Triggering invalidate()")
            updateData()
            invalidate()
        }
    }

    init {
        Log.d(TAG, "MyRenderer initialized")
        walletIcon = context.getDrawable(R.drawable.ic_wallet)
        chartIcon = context.getDrawable(R.drawable.ic_trending_up)
        listIcon = context.getDrawable(R.drawable.ic_list)
        
        walletIcon?.setTint(Color.CYAN)
        chartIcon?.setTint(Color.GREEN)
        listIcon?.setTint(Color.YELLOW)
        
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)

        updateData()
        loadBackground()
    }
    
    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
        super.onDestroy()
    }
    
    private fun updateData() {
        totalValue = prefs.getString("total_value", "0.00") ?: "0.00"
        dailyPnl = prefs.getString("daily_pnl", "0.00") ?: "0.00"
        openPositions = prefs.getString("open_positions", "0") ?: "0"
        
        val newImageTimestamp = prefs.getLong("image_timestamp", 0)
        if (newImageTimestamp != lastImageTimestamp) {
            lastImageTimestamp = newImageTimestamp
            loadBackground()
        }
    }

    private fun loadBackground() {
        val file = File(context.filesDir, "background.png")
        if (file.exists()) {
            try {
                backgroundBitmap = BitmapFactory.decodeFile(file.absolutePath)
                scaledBackground = null
            } catch (e: Exception) {
                Log.e(TAG, "Error loading background", e)
            }
        }
    }

    override fun render(canvas: Canvas, bounds: Rect, zonedDateTime: ZonedDateTime) {
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()
        
        val isAmbient = renderParameters.drawMode == androidx.wear.watchface.DrawMode.AMBIENT

        val userStyle = userStyleRepo.userStyle.value
        val layoutOption = userStyle[androidx.wear.watchface.style.UserStyleSetting.Id(MyWatchFaceService.LAYOUT_STYLE_ID)] as? androidx.wear.watchface.style.UserStyleSetting.ListUserStyleSetting.ListOption
        val colorOption = userStyle[androidx.wear.watchface.style.UserStyleSetting.Id(MyWatchFaceService.COLOR_STYLE_ID)] as? androidx.wear.watchface.style.UserStyleSetting.ListUserStyleSetting.ListOption

        val isDashboardMode = layoutOption?.id?.toString() != "custom"
        
        val accentColor = when(colorOption?.id?.toString()) {
            "green" -> Color.GREEN
            "red" -> Color.RED
            "gold" -> Color.rgb(255, 215, 0)
            "white" -> Color.WHITE
            else -> Color.CYAN
        }

        if (!isAmbient && backgroundBitmap != null) {
            if (scaledBackground == null || scaledBackground?.width != bounds.width()) {
                scaledBackground = Bitmap.createScaledBitmap(backgroundBitmap!!, bounds.width(), bounds.height(), true)
            }
            canvas.drawBitmap(scaledBackground!!, 0f, 0f, null)
            canvas.drawColor(Color.parseColor("#66000000"))
        } else {
            canvas.drawColor(Color.BLACK)
        }

        if (isAmbient) {
            timePaint.textAlign = Paint.Align.CENTER
            timePaint.textSize = 80f
            timePaint.isFakeBoldText = false
            timePaint.isAntiAlias = false 
            
            val centerX = bounds.centerX().toFloat()
            val centerY = bounds.centerY().toFloat()
            
            val timeText = zonedDateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
            canvas.drawText(timeText, centerX, centerY + 20f, timePaint)
            
            timePaint.isAntiAlias = true
            timePaint.isFakeBoldText = true
            timePaint.textAlign = Paint.Align.LEFT
            timePaint.textSize = 80f 
            return 
        }

        val centerX = bounds.centerX().toFloat()
        val centerY = bounds.centerY().toFloat()

        // LEFT SIDE: Clock (Common)
        val leftMargin = width * 0.1f // Moved left from 0.12f
        val clockY = centerY - 20f

        val timeText = zonedDateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        canvas.drawText(timeText, leftMargin, clockY, timePaint)

        val dateText = zonedDateTime.format(DateTimeFormatter.ofPattern("EEE, dd MMM"))
        canvas.drawText(dateText, leftMargin + 5f, clockY + 50f, datePaint)

        if (isDashboardMode) {
            // --- DASHBOARD LAYOUT ---
            
            val rightStart = width * 0.53f // Moved back to 0.53f (balanced)
            val iconSize = 35 // Slightly smaller icons too (was 40)
            var currentY = centerY - 80f 

            // 1. Total Value
            walletIcon?.setTint(accentColor)
            walletIcon?.setBounds(
                rightStart.toInt(), 
                (currentY - iconSize/2).toInt(), 
                (rightStart + iconSize).toInt(), 
                (currentY + iconSize/2).toInt()
            )
            walletIcon?.draw(canvas)
            
            canvas.drawText("Portfolio", rightStart + iconSize + 15f, currentY - 10f, dataLabelPaint)
            canvas.drawText("$${totalValue}", rightStart + iconSize + 15f, currentY + 20f, dataValuePaint)

            // 2. Daily PnL
            currentY += 70f
            chartIcon?.setTint(if (dailyPnl.startsWith("-")) Color.RED else Color.GREEN) // PnL logic overrides style
            chartIcon?.setBounds(
                rightStart.toInt(), 
                (currentY - iconSize/2).toInt(), 
                (rightStart + iconSize).toInt(), 
                (currentY + iconSize/2).toInt()
            )
            chartIcon?.draw(canvas)
            
            // Color PnL Text
            val pnlVal = dailyPnl.replace(",", ".").toDoubleOrNull() ?: 0.0
            dataValuePaint.color = if (pnlVal >= 0) Color.GREEN else Color.RED
            
            canvas.drawText("Daily PnL", rightStart + iconSize + 15f, currentY - 10f, dataLabelPaint)
            canvas.drawText("${if(pnlVal>=0) "+" else ""}$dailyPnl", rightStart + iconSize + 15f, currentY + 20f, dataValuePaint)
            
            // Reset color
            dataValuePaint.color = Color.WHITE

            // 3. Open Positions
            currentY += 70f
            listIcon?.setTint(accentColor)
            listIcon?.setBounds(
                rightStart.toInt(), 
                (currentY - iconSize/2).toInt(), 
                (rightStart + iconSize).toInt(), 
                (currentY + iconSize/2).toInt()
            )
            listIcon?.draw(canvas)
            
            canvas.drawText("Positions", rightStart + iconSize + 15f, currentY - 10f, dataLabelPaint)
            canvas.drawText(openPositions, rightStart + iconSize + 15f, currentY + 20f, dataValuePaint)

            // Reload data periodically
            updateData()
            
        } else {
            // --- CUSTOM COMPLICATIONS LAYOUT ---
            // Draw complications
            for ((_, complication) in complicationSlotsManager.complicationSlots) {
                if (complication.enabled) {
                    complication.render(canvas, zonedDateTime, renderParameters)
                }
            }
        }
    }

    override fun renderHighlightLayer(canvas: Canvas, bounds: Rect, zonedDateTime: ZonedDateTime) {
        // Not used
    }
}
