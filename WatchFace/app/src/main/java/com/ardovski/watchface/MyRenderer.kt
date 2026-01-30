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

    private var walletIcon: android.graphics.drawable.Drawable? = null
    private var chartIcon: android.graphics.drawable.Drawable? = null
    private var listIcon: android.graphics.drawable.Drawable? = null

    private var totalValue: String = "0.00"
    private var dailyPnl: String = "0.00"
    private var openPositions: String = "0"
    
    // Paints
    private val timePaint = Paint().apply {
        color = Color.WHITE
        textSize = 90f // Bigger time
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
        isFakeBoldText = true
        setShadowLayer(5f, 2f, 2f, Color.BLACK)
    }

    private val datePaint = Paint().apply {
        color = Color.LTGRAY
        textSize = 30f
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
        setShadowLayer(3f, 1f, 1f, Color.BLACK)
    }
    
    private val dataLabelPaint = Paint().apply {
        color = Color.LTGRAY
        textSize = 24f
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }

    private val dataValuePaint = Paint().apply {
        color = Color.WHITE
        textSize = 34f
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
        isFakeBoldText = true
        setShadowLayer(3f, 1f, 1f, Color.BLACK)
    }

    private var backgroundBitmap: Bitmap? = null
    private var scaledBackground: Bitmap? = null
    private var lastImageTimestamp: Long = 0
    private val prefs: SharedPreferences = context.getSharedPreferences("watch_face_prefs", Context.MODE_PRIVATE)

    init {
        Log.d(TAG, "MyRenderer initialized")
        walletIcon = context.getDrawable(R.drawable.ic_wallet)
        chartIcon = context.getDrawable(R.drawable.ic_trending_up)
        listIcon = context.getDrawable(R.drawable.ic_list)
        
        // Tint icons
        walletIcon?.setTint(Color.CYAN)
        chartIcon?.setTint(Color.GREEN)
        listIcon?.setTint(Color.YELLOW)
        
        updateData()
        loadBackground()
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
        
        Log.d(TAG, "Data updated: Val=$totalValue, PnL=$dailyPnl, Pos=$openPositions")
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
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()
        
        val isAmbient = renderParameters.drawMode == androidx.wear.watchface.DrawMode.AMBIENT

        // --- BACKGROUND ---
        if (!isAmbient && backgroundBitmap != null) {
            if (scaledBackground == null || scaledBackground?.width != bounds.width()) {
                scaledBackground = Bitmap.createScaledBitmap(backgroundBitmap!!, bounds.width(), bounds.height(), true)
            }
            canvas.drawBitmap(scaledBackground!!, 0f, 0f, null)
             // Dark overlay for better readability
            canvas.drawColor(Color.parseColor("#66000000"))
        } else {
            // Black background for Ambient or if no image
            canvas.drawColor(Color.BLACK)
        }

        // --- CLOCK SETUP ---
        // Ambient: Center, Thinner. Interactive: Left, Bold.
        if (isAmbient) {
            timePaint.textAlign = Paint.Align.CENTER
            timePaint.textSize = 80f
            timePaint.isFakeBoldText = false
            timePaint.isAntiAlias = false // Save battery
            
            val centerX = bounds.centerX().toFloat()
            val centerY = bounds.centerY().toFloat()
            
            val timeText = zonedDateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
            canvas.drawText(timeText, centerX, centerY + 20f, timePaint)
            
            // Restore paint for next frame if needed (though we set it every frame usually)
            timePaint.isAntiAlias = true
            timePaint.isFakeBoldText = true
            timePaint.textAlign = Paint.Align.LEFT
            timePaint.textSize = 90f
            return // Stop here for Ambient
        }

        // --- INTERACTIVE MODE ---
        val centerX = bounds.centerX().toFloat()
        val centerY = bounds.centerY().toFloat()

        // LEFT SIDE: Clock
        val leftMargin = width * 0.15f
        val clockY = centerY - 20f

        val timeText = zonedDateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        canvas.drawText(timeText, leftMargin, clockY, timePaint)

        val dateText = zonedDateTime.format(DateTimeFormatter.ofPattern("EEE, dd MMM"))
        canvas.drawText(dateText, leftMargin + 5f, clockY + 50f, datePaint)

        // RIGHT SIDE: Data Dashboard
        val rightStart = width * 0.55f
        val iconSize = 40
        var currentY = centerY - 80f // Start a bit higher

        // 1. Total Value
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
        chartIcon?.setBounds(
            rightStart.toInt(), 
            (currentY - iconSize/2).toInt(), 
            (rightStart + iconSize).toInt(), 
            (currentY + iconSize/2).toInt()
        )
        chartIcon?.draw(canvas)
        
        // Color PnL
        val pnlVal = dailyPnl.replace(",", ".").toDoubleOrNull() ?: 0.0
        dataValuePaint.color = if (pnlVal >= 0) Color.GREEN else Color.RED
        
        canvas.drawText("Daily PnL", rightStart + iconSize + 15f, currentY - 10f, dataLabelPaint)
        canvas.drawText("${if(pnlVal>=0) "+" else ""}$dailyPnl", rightStart + iconSize + 15f, currentY + 20f, dataValuePaint)
        
        // Reset color
        dataValuePaint.color = Color.WHITE

        // 3. Open Positions
        currentY += 70f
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
    }

    override fun renderHighlightLayer(canvas: Canvas, bounds: Rect, zonedDateTime: ZonedDateTime) {
        // Not used
    }
}
