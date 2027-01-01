package com.wharf.rummybot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class CaptureService : Service() {

    companion object {
        const val TAG = "RummyBot"
        const val CHANNEL_ID = "rummybot_cap"
    }

    private var projection: MediaProjection? = null
    private var vdisplay: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private val parser = CardParser()
    private val engine = RummyEngine()
    private var lastRun = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val code = intent?.getIntExtra("code", 0) ?: return START_NOT_STICKY
        val data: Intent? = intent.getParcelableExtra("data")
        if (data == null) return START_NOT_STICKY

        createChannel()
        val notif = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("RummyBot")
            .setContentText("Screen capture running")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
        startForeground(1, notif)

        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mpm.getMediaProjection(code, data)

        val dm = resources.displayMetrics
        reader = ImageReader.newInstance(
            dm.widthPixels, dm.heightPixels, 1, 2
        )
        vdisplay = projection?.createVirtualDisplay(
            "rummycap",
            dm.widthPixels, dm.heightPixels, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface, null, null
        )

        reader?.setOnImageAvailableListener({ r ->
            val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val plane = img.planes[0]
                val buf = plane.buffer
                val bmp = Bitmap.createBitmap(
                    dm.widthPixels, dm.heightPixels, Bitmap.Config.ARGB_8888
                )
                buf.rewind()
                bmp.copyPixelsFromBuffer(buf)
                runOcr(bmp)
            } finally {
                img.close()
            }
        }, null)

        return START_STICKY
    }

    private fun runOcr(bmp: Bitmap) {
        val now = System.currentTimeMillis()
        if (now - lastRun < 1500) return
        lastRun = now

        val image = InputImage.fromBitmap(bmp, 0)
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            .process(image)
            .addOnSuccessListener { res ->
                val hand = parser.parseHand(res.text.lines())
                if (hand.size >= 10) {
                    val (discard, melds) = engine.bestDiscard(hand)
                    Log.d(TAG, "hand=$hand discard=$discard melds=$melds")
                } else {
                    Log.d(TAG, "raw=${res.text.replace("\n", " | ")}")
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "ocr fail: ${e.message}")
            }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID, "RummyBot", NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        vdisplay?.release()
        reader?.close()
        projection?.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
