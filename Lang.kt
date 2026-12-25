package com.example.qx
import android.content.Context
fun Context.t(en: String, bn: String) =
  if (getSharedPreferences("h", Context.MODE_PRIVATE).getBoolean("bn", false)) bn else en
fun Context.reason(s: String): String = listOf(
  "EMA 9/21 trend" to "EMA 9/21 ট্রেন্ড", "EMA 50 side" to "EMA 50 অবস্থান", "Bollinger band break" to "বলিঞ্জার ব্যান্ড ব্রেক",
  "3-candle momentum" to "৩ ক্যান্ডেল মোমেন্টাম", "Bullish engulfing" to "বুলিশ এনগালফিং", "Bearish engulfing" to "বেয়ারিশ এনগালফিং",
  "Hammer / pin bar" to "হ্যামার / পিন বার", "Shooting star" to "শুটিং স্টার", "Near support" to "সাপোর্টের কাছে",
  "Near resistance" to "রেজিস্ট্যান্সের কাছে", "Volatility spike: wait" to "অস্থিরতা বেশি: অপেক্ষা করুন"
).fold(s) { acc, (e, b) -> acc.replace(e, t(e, b)) }
