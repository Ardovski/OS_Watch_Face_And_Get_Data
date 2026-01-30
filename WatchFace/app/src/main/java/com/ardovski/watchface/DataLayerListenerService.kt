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
                    val dataMapItem = DataMapItem.fromDataItem(event.dataItem)
                    val customText = dataMapItem.dataMap.getString("text")
                    val color = dataMapItem.dataMap.getInt("color", -1)
                    val asset = dataMapItem.dataMap.getAsset("backgroundImage")

                    Log.d(TAG, "Received: text=$customText, color=$color, hasAsset=${asset != null}")

                    val prefs = getSharedPreferences("watch_face_prefs", Context.MODE_PRIVATE)
                    val editor = prefs.edit()
                    
                    if (customText != null) {
                        editor.putString("custom_text", customText)
                        Log.d(TAG, "Saved custom_text: $customText")
                    }
                    if (color != -1) {
                        editor.putInt("custom_color", color)
                        Log.d(TAG, "Saved custom_color: $color")
                    }
                    
                    editor.apply()
                    Log.d(TAG, "Preferences saved!")

                    if (asset != null) {
                        loadBitmapFromAsset(asset)
                    }
                }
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
