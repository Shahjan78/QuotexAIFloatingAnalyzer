package com.example.qx
import android.app.Activity
import android.content.Intent
import android.media.projection.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("h", MODE_PRIVATE) }
  override fun onCreate(b: Bundle?) { super.onCreate(b) }
  override fun onResume() { super.onResume(); show() }
  private fun show() {
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 96, 40, 40) }
    fun text(s: String, size: Float = 14f, color: Int = 0xFFE6EDF3.toInt()) =
      box.addView(TextView(this).apply { text = s; textSize = size; setTextColor(color); setPadding(0, 12, 0, 12) })
    fun button(s: String, f: () -> Unit) = box.addView(Button(this).apply { text = s; setOnClickListener { f() } })
    val last = prefs.getString("last", "WAIT")!!; val hit = prefs.getInt("hit", -1)
    text("Quotex AI Floating Analyzer", 20f)
    text(last, 40f, if (last.startsWith("CALL")) 0xFF22C55E.toInt() else if (last.startsWith("PUT")) 0xFFEF4444.toInt() else 0xFFF59E0B.toInt())
    text(if (hit < 0) t("Confidence: unverified", "কনফিডেন্স: যাচাই হয়নি") else t("Backtest hit rate", "ব্যাকটেস্ট সাফল্য") + ": $hit%")
    box.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { progress = maxOf(hit, 0) })
    button(t("Start floating button", "ফ্লোটিং বাটন চালু করুন")) { start() }
    button(t("Stop", "বন্ধ করুন")) { stopService(Intent(this, OverlayService::class.java)) }
    button("বাংলা / English") { prefs.edit().putBoolean("bn", !prefs.getBoolean("bn", false)).apply(); show() }
    button(t("Last signal WON", "শেষ সিগন্যাল জিতেছে")) { mark("won") }
    button(t("Last signal LOST", "শেষ সিগন্যাল হেরেছে")) { mark("lost") }
    val w = prefs.getInt("won", 0); val l = prefs.getInt("lost", 0)
    text(t("Your recorded accuracy", "আপনার রেকর্ড করা নির্ভুলতা") + ": " + if (w + l > 0) "${100 * w / (w + l)}% ($w/${w + l})" else "—", 16f)
    text(t("Not financial advice. No profit guarantee.", "এটি আর্থিক পরামর্শ নয়। লাভের নিশ্চয়তা নেই।"), 12f, 0xFFF59E0B.toInt())
    text(t("History", "ইতিহাস") + "\n\n" + prefs.getString("log", ""))
    setContentView(ScrollView(this).apply { setBackgroundColor(0xFF0D1117.toInt()); addView(box) })
  }
  private fun mark(key: String) {
    if (!prefs.getBoolean("open", false)) return
    prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).putBoolean("open", false).apply(); show()
  }
  private fun start() {
    if (!Settings.canDrawOverlays(this)) {
      startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))); return
    }
    val m = getSystemService(MediaProjectionManager::class.java)
    val i = if (Build.VERSION.SDK_INT >= 34)
      m.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
      else m.createScreenCaptureIntent()
    startActivityForResult(i, 1)
  }
  override fun onActivityResult(req: Int, res: Int, data: Intent?) {
    if (res != RESULT_OK || data == null) return
    startForegroundService(Intent(this, OverlayService::class.java).putExtra("res", res).putExtra("data", data))
    moveTaskToBack(true)
  }
}
