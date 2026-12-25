package com.example.qx
import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.*
import android.hardware.display.*
import android.media.ImageReader
import android.media.projection.*
import android.os.*
import android.view.*
import android.widget.*
import java.util.Date
import kotlin.math.abs
import kotlin.math.sqrt

class OverlayService : Service() {
  private val wm by lazy { getSystemService(WindowManager::class.java) }
  private val main = Handler(Looper.getMainLooper())
  private var projection: MediaProjection? = null
  private var display: VirtualDisplay? = null
  private var reader: ImageReader? = null
  private var bubble: TextView? = null
  private var panel: TextView? = null
  override fun onBind(i: Intent?): IBinder? = null

  private fun params(px: Int, py: Int) = WindowManager.LayoutParams(-2, -2,
    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
  ).apply { gravity = Gravity.TOP or Gravity.START; x = px; y = py }

  override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
    if (i == null || projection != null) return START_NOT_STICKY
    getSystemService(NotificationManager::class.java)
      .createNotificationChannel(NotificationChannel("c", "Capture", NotificationManager.IMPORTANCE_LOW))
    startForeground(1, Notification.Builder(this, "c").setSmallIcon(android.R.drawable.ic_menu_view)
      .setContentTitle("Analyzer running").build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
    val data = i.getParcelableExtra<Intent>("data")!!
    projection = getSystemService(MediaProjectionManager::class.java).getMediaProjection(i.getIntExtra("res", 0), data)
    projection!!.registerCallback(object : MediaProjection.Callback() { override fun onStop() {
      Toast.makeText(this@OverlayService, t("Capture session ended. Start again in the app.", "ক্যাপচার শেষ। অ্যাপ থেকে আবার চালু করুন।"), Toast.LENGTH_LONG).show()
      stopSelf()
    } }, main)
    val b = wm.currentWindowMetrics_()
    reader = ImageReader.newInstance(b.x, b.y, PixelFormat.RGBA_8888, 2)
    display = projection!!.createVirtualDisplay("qx", b.x, b.y, resources.displayMetrics.densityDpi,
      DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader!!.surface, null, null)
    addBubble()
    return START_NOT_STICKY
  }
  private fun WindowManager.currentWindowMetrics_(): Point =
    Point().also { @Suppress("DEPRECATION") defaultDisplay.getRealSize(it) }

  private fun addBubble() {
    val v = TextView(this).apply { text = " AI "; textSize = 22f; setTextColor(Color.WHITE)
      setBackgroundColor(0xDD1565C0.toInt()); setPadding(24, 24, 24, 24) }
    val p = params(20, 300); var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
    v.setOnTouchListener { _, e ->
      when (e.action) {
        MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = p.x; oy = p.y; moved = false }
        MotionEvent.ACTION_MOVE -> {
          if (abs(e.rawX - sx) + abs(e.rawY - sy) > 20) moved = true
          if (moved) { p.x = ox + (e.rawX - sx).toInt(); p.y = oy + (e.rawY - sy).toInt(); wm.updateViewLayout(v, p) }
        }
        MotionEvent.ACTION_UP -> if (!moved) capture()
      }
      true
    }
    wm.addView(v, p); bubble = v
  }
  private fun hidePanel() { panel?.let { wm.removeView(it) }; panel = null }

  private fun capture() {
    hidePanel()
    reader?.acquireLatestImage()?.close()
    bubble?.visibility = View.INVISIBLE
    main.postDelayed({
      val img = reader?.acquireLatestImage()
      bubble?.visibility = View.VISIBLE
      if (img == null) { show("WAIT\n" + t("Capture failed, tap again", "ক্যাপচার ব্যর্থ, আবার ট্যাপ করুন")); return@postDelayed }
      val pl = img.planes[0]
      val bmp = Bitmap.createBitmap(pl.rowStride / pl.pixelStride, img.height, Bitmap.Config.ARGB_8888)
      bmp.copyPixelsFromBuffer(pl.buffer)
      val w = img.width; img.close()
      Thread {
        val text = try { report(Bitmap.createBitmap(bmp, 0, 0, w, bmp.height)) } catch (e: Exception) { "WAIT\nError: ${e.message}" }
        main.post { show(text) }
      }.start()
    }, 350)
  }
  private fun report(bmp: Bitmap): String {
    if (Vision.blocked(bmp)) return "WAIT\n" + t("Screen is black: capture is blocked", "স্ক্রিন কালো: ক্যাপচার ব্লক করা হয়েছে")
    val k = Vision.detect(bmp)
    val s = Engine.analyze(k)
    val name = when (s.dir) { 1 -> "CALL ▲"; -1 -> "PUT ▼"; else -> "WAIT" }
    var hit = -1
    var stats = t("Confidence: n/a", "কনফিডেন্স: প্রযোজ্য নয়")
    if (s.dir != 0) {
      val (win, n) = Engine.backtest(k, s.dir)
      if (n < 30) stats = t("Confidence: unverified", "কনফিডেন্স: যাচাই হয়নি") + " ($win/$n, 30+)"
      else {
        val p = win.toDouble() / n; val z = 1.96; val d = 1 + z * z / n
        val mid = (p + z * z / (2 * n)) / d; val half = z * sqrt(p * (1 - p) / n + z * z / (4.0 * n * n)) / d
        hit = (100 * p).toInt()
        stats = t("Backtest hit rate", "ব্যাকটেস্ট সাফল্য") + ": $hit% ($win/$n), 95%: ${(100 * (mid - half)).toInt()}–${(100 * (mid + half)).toInt()}%"
      }
    }
    val head = if (k.size < Engine.MIN) t("Chart not recognised well enough", "চার্ট যথেষ্টভাবে শনাক্ত হয়নি") + "\n" else ""
    val levels = if (k.size < Engine.MIN) "" else "\n" + t("Support / resistance, % from screen top", "সাপোর্ট / রেজিস্ট্যান্স, স্ক্রিনের উপর থেকে %") +
      ": ${(-s.support * 100 / bmp.height).toInt()} / ${(-s.resistance * 100 / bmp.height).toInt()}"
    val why = s.reasons.joinToString("\n") { reason(it) }
    val out = "$name\n$head$stats\n" + t("Candles read", "পড়া ক্যান্ডেল") + ": ${k.size}$levels\n$why\n${Date()}"
    val p = getSharedPreferences("h", MODE_PRIVATE)
    p.edit().putString("log", (out + "\n\n" + p.getString("log", "")).take(8000))
      .putBoolean("open", s.dir != 0).putString("last", name).putInt("hit", hit).apply()
    return out
  }
  private fun show(t: String) {
    if (projection == null) return
    hidePanel()
    panel = TextView(this).apply { text = "$t\n[tap to close]"; setTextColor(Color.WHITE)
      setBackgroundColor(0xEE101418.toInt()); setPadding(32, 32, 32, 32); setOnClickListener { hidePanel() } }
    wm.addView(panel, params(20, 420))
  }
  override fun onDestroy() {
    hidePanel(); bubble?.let { wm.removeView(it) }
    display?.release(); reader?.close(); val p = projection; projection = null; p?.stop()
  }
}
