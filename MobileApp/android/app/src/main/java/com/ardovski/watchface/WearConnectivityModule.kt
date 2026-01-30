package com.ardovski.watchface

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

class WearConnectivityModule(reactContext: ReactApplicationContext) : ReactContextBaseJavaModule(reactContext) {

    private val dataClient = Wearable.getDataClient(reactContext)
    private val executor = Executors.newSingleThreadExecutor()

    override fun getName(): String {
        return "WearConnectivity"
    }

    @ReactMethod
    fun sendMessage(path: String, text: String, color: Int, promise: Promise) {
        val putDataMapReq = PutDataMapRequest.create(path)
        putDataMapReq.dataMap.putString("text", text)
        putDataMapReq.dataMap.putInt("color", color)
        // Timestamp to ensure data triggers a change event
        putDataMapReq.dataMap.putLong("timestamp", System.currentTimeMillis())
        
        val putDataReq = putDataMapReq.asPutDataRequest()
        putDataReq.setUrgent()

        val task = dataClient.putDataItem(putDataReq)
        task.addOnSuccessListener {
            promise.resolve("Data sent successfully")
        }.addOnFailureListener {
            promise.reject("SEND_ERROR", it)
        }
    }

    @ReactMethod
    fun sendImage(path: String, imageUri: String, promise: Promise) {
        executor.execute {
            try {
                val bitmap = loadBitmapFromUri(imageUri)
                if (bitmap != null) {
                    val asset = createAssetFromBitmap(bitmap)
                    val putDataMapReq = PutDataMapRequest.create(path)
                    putDataMapReq.dataMap.putAsset("backgroundImage", asset)
                    putDataMapReq.dataMap.putLong("timestamp", System.currentTimeMillis())
                    
                    val putDataReq = putDataMapReq.asPutDataRequest()
                    putDataReq.setUrgent()

                    Tasks.await(dataClient.putDataItem(putDataReq))
                    promise.resolve("Image sent successfully")
                } else {
                    promise.reject("IMAGE_ERROR", "Could not load image from URI")
                }
            } catch (e: Exception) {
                promise.reject("SEND_ERROR", e)
            }
        }
    }

    @ReactMethod
    fun checkConnection(promise: Promise) {
        executor.execute {
            try {
                val nodes = Tasks.await(Wearable.getNodeClient(reactApplicationContext).connectedNodes)
                if (nodes.isEmpty()) {
                    promise.resolve("No connected watches found.")
                } else {
                    val sb = StringBuilder("Connected nodes:\n")
                    for (node in nodes) {
                        sb.append("${node.displayName} (${node.id})\n")
                    }
                    promise.resolve(sb.toString())
                }
            } catch (e: Exception) {
                promise.reject("CONNECTION_ERROR", e)
            }
        }
    }

    private fun loadBitmapFromUri(imageUri: String): Bitmap? {
        return try {
            val inputStream = reactApplicationContext.contentResolver.openInputStream(Uri.parse(imageUri))
            BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun createAssetFromBitmap(bitmap: Bitmap): Asset {
        val byteStream = ByteArrayOutputStream()
        // Compress to PNG (can be adjusted to JPEG for size) and 100 quality
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, byteStream) 
        return Asset.createFromBytes(byteStream.toByteArray())
    }
}
