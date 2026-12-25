package com.example.qx
import kotlin.math.*

/** Prices are screen pixels, flipped so higher = higher price. */
data class Candle(val o: Double, val h: Double, val l: Double, val c: Double) { val up get() = c > o }
data class Signal(val dir: Int, val reasons: List<String>, val support: Double, val resistance: Double)

object Engine {
  const val MIN = 35
  private fun ema(x: List<Double>, n: Int): List<Double> {
    var e = x[0]; val k = 2.0 / (n + 1)
    return x.map { e += k * (it - e); e }
  }
  fun analyze(k: List<Candle>): Signal {
    if (k.size < MIN) return Signal(0, listOf("Only ${k.size} candles; need $MIN"), 0.0, 0.0)
    val x = k.map { it.c }; val c = x.last(); val why = mutableListOf<String>(); var score = 0
    fun vote(v: Int, t: String) { if (v != 0) { score += v; why += (if (v > 0) "▲ " else "▼ ") + t } }
    val e9 = ema(x, 9).last(); val e21 = ema(x, 21).last()
    vote(if (c > e9 && e9 > e21) 2 else if (c < e9 && e9 < e21) -2 else 0, "EMA 9/21 trend")
    if (x.size >= 50) vote(sign(c - ema(x, 50).last()).toInt(), "EMA 50 side")
    val d = x.zipWithNext { a, b -> b - a }
    var g = d.take(14).sumOf { max(it, 0.0) } / 14; var s = d.take(14).sumOf { max(-it, 0.0) } / 14
    d.drop(14).forEach { g = (g * 13 + max(it, 0.0)) / 14; s = (s * 13 + max(-it, 0.0)) / 14 }
    val rsi = if (g + s == 0.0) 50.0 else 100 * g / (g + s)
    vote(if (rsi < 30) 1 else if (rsi > 70) -1 else 0, "RSI ${rsi.roundToInt()}")
    val macd = ema(x, 12).zip(ema(x, 26)) { a, b -> a - b }
    vote(sign(macd.last() - ema(macd, 9).last()).toInt(), "MACD")
    val w = x.takeLast(20); val m = w.average(); val sd = sqrt(w.sumOf { (it - m).pow(2) } / 20)
    vote(if (c < m - 2 * sd) 1 else if (c > m + 2 * sd) -1 else 0, "Bollinger band break")
    vote(sign(c - x[x.size - 4]).toInt(), "3-candle momentum")
    val a = k[k.size - 2]; val b = k.last(); val body = abs(b.c - b.o)
    if (b.up && !a.up && b.c >= a.o && b.o <= a.c) vote(2, "Bullish engulfing")
    if (!b.up && a.up && b.c <= a.o && b.o >= a.c) vote(-2, "Bearish engulfing")
    if (min(b.o, b.c) - b.l > 2 * body && b.h - max(b.o, b.c) < body) vote(1, "Hammer / pin bar")
    if (b.h - max(b.o, b.c) > 2 * body && min(b.o, b.c) - b.l < body) vote(-1, "Shooting star")
    val prev = k.dropLast(1).takeLast(40)
    val sup = prev.minOf { it.l }; val res = prev.maxOf { it.h }
    val atr = k.takeLast(14).map { it.h - it.l }.average()
    if (c - sup in 0.0..atr) vote(1, "Near support")
    if (res - c in 0.0..atr) vote(-1, "Near resistance")
    var dir = if (score >= 4) 1 else if (score <= -4) -1 else 0
    if (b.h - b.l > 2.5 * atr) { dir = 0; why += "Volatility spike: wait" }
    return Signal(dir, why, sup, res)
  }
  /** Walk-forward test: each prediction sees only earlier candles. Returns wins to total. */
  fun backtest(k: List<Candle>, dir: Int): Pair<Int, Int> {
    var win = 0; var n = 0
    for (i in MIN until k.size) {
      if (analyze(k.subList(0, i)).dir != dir || k[i].c == k[i].o) continue
      n++; if (k[i].up == (dir > 0)) win++
    }
    return win to n
  }
}
