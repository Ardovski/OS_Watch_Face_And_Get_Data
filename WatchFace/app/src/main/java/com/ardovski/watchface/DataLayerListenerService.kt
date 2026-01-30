package com.ardovski.watchface

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.InputStream

class DataLayerListenerService : WearableListenerService() {

    companion object {
        private const val TAG = "DataLayerListener"
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "=== DataLayerListenerService CREATED ===")
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        super.onDataChanged(dataEvents)
        Log.d(TAG, "=== onDataChanged called with ${dataEvents.count} events ===")

        dataEvents.forEach { event ->
            Log.d(TAG, "Event type: ${event.type}, path: ${event.dataItem.uri.path}")
            
            if (event.type == DataEvent.TYPE_CHANGED) {
                val path = event.dataItem.uri.path
                Log.d(TAG, "Processing path: $path")
                
                if (path == "/custom_data") {
                    // ... existing custom_data handling ...
                    val dataMapItem = DataMapItem.fromDataItem(event.dataItem)
                    val customText = dataMapItem.dataMap.getString("text")
                    val color = dataMapItem.dataMap.getInt("color", -1)
                    val asset = dataMapItem.dataMap.getAsset("backgroundImage")

                    Log.d(TAG, "Received custom_data: text=$customText")

                    val prefs = getSharedPreferences("watch_face_prefs", Context.MODE_PRIVATE)
                    val editor = prefs.edit()
                    
                    if (customText != null) {
                        try {
                            // Try to parse as JSON for dashboard data if sent via this path/method
                            val json = org.json.JSONObject(customText)
                            val totalValue = json.optString("total_value", "0.00")
                            val dailyPnl = json.optString("daily_pnl", "0.00")
                            val openPositions = json.optString("open_positions", "0")
                            
                            editor.putString("total_value", totalValue)
                            editor.putString("daily_pnl", dailyPnl)
                            editor.putString("open_positions", openPositions)
                            Log.d(TAG, "Parsed JSON: Val=$totalValue, PnL=$dailyPnl, Pos=$openPositions")
                        } catch (e: Exception) {
                            // Not JSON, treat as simple text
                            editor.putString("custom_text", customText)
                            Log.d(TAG, "Saved simple text: $customText")
                        }
                    }
                    if (color != -1) {
                        editor.putInt("custom_color", color)
                    }
                    
                    editor.apply()

                    if (asset != null) {
                        loadBitmapFromAsset(asset)
                    }
                } else if (path == "/dashboard_data") {
                     val dataMapItem = DataMapItem.fromDataItem(event.dataItem)
                     // WearConnectivityModule sends data under "text" key
                     val jsonStr = dataMapItem.dataMap.getString("text")
                     Log.d(TAG, "Received dashboard_data: $jsonStr")
                     
                     if (jsonStr != null) {
                         try {
                             val json = org.json.JSONObject(jsonStr)
                             val totalValue = json.optString("total_value", "0.00")
                             val dailyPnl = json.optString("daily_pnl", "0.00")
                             val openPositions = json.optString("open_positions", "0")
                             
                             val prefs = getSharedPreferences("watch_face_prefs", Context.MODE_PRIVATE)
                             prefs.edit()
                                 .putString("total_value", totalValue)
                                 .putString("daily_pnl", dailyPnl)
                                 .putString("open_positions", openPositions)
                                 .apply()
                         } catch (e: Exception) {
                             Log.e(TAG, "Error parsing dashboard JSON", e)
                         }
                     }
                }
            }
        }
    }

    override fun onMessageReceived(messageEvent: com.google.android.gms.wearable.MessageEvent) {
        super.onMessageReceived(messageEvent)
        Log.d(TAG, "=== onMessageReceived: ${messageEvent.path} ===")
        
        val path = messageEvent.path
        if (path == "/dashboard_data") {
            try {
                val jsonStr = String(messageEvent.data, java.nio.charset.StandardCharsets.UTF_8)
                Log.d(TAG, "Received message: $jsonStr")
                 
                val json = org.json.JSONObject(jsonStr)
                val totalValue = json.optString("total_value", "0.00")
                val dailyPnl = json.optString("daily_pnl", "0.00")
                val openPositions = json.optString("open_positions", "0")
                 
                val prefs = getSharedPreferences("watch_face_prefs", Context.MODE_PRIVATE)
                prefs.edit()
                     .putString("total_value", totalValue)
                     .putString("daily_pnl", dailyPnl)
                     .putString("open_positions", openPositions)
                     .apply()
                     
                Log.d(TAG, "Message Parsed & Saved: Val=$totalValue")
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing message payload", e)
            }
        }
    }

    private fun loadBitmapFromAsset(asset: Asset) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "Loading bitmap from asset...")
                val assetInputStream: InputStream? =
                    Wearable.getDataClient(applicationContext).getFdForAsset(asset).await().inputStream
                
                if (assetInputStream != null) {
                    val bitmap = BitmapFactory.decodeStream(assetInputStream)
                    val filename = "background.png"
                    applicationContext.openFileOutput(filename, Context.MODE_PRIVATE).use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                    
                    // Update timestamp in preferences to notify renderer
                    val prefs = getSharedPreferences("watch_face_prefs", Context.MODE_PRIVATE)
                    prefs.edit().putLong("image_timestamp", System.currentTimeMillis()).apply()
                    
                    Log.d(TAG, "Background image saved and timestamp updated!")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading asset", e)
            }
        }
    }
}
