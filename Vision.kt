package com.example.qx
import android.graphics.*

/** Reads green/red candles from the chart area of a screenshot. */
object Vision {
  private fun colored(p: Int, hsv: FloatArray): Boolean {
    Color.colorToHSV(p, hsv)
    return hsv[1] > .5f && hsv[2] > .4f && (hsv[0] in 90f..170f || hsv[0] < 18f || hsv[0] > 340f)
  }
  /** Tallest band not interrupted by large green/red blocks (buttons, banners). */
  fun chartArea(img: Bitmap): Pair<Int, Int> {
    val row = IntArray(img.width); val hsv = FloatArray(3)
    val end = (img.height * .9).toInt(); var start = (img.height * .1).toInt()
    var best = start to start; var heavy = 0
    for (y in start..end) {
      img.getPixels(row, 0, img.width, 0, y, img.width, 1)
      heavy = if (row.count { colored(it, hsv) } > img.width * .35) heavy + 1 else 0
      val block = heavy > img.height * .012
      if (block || y == end) {
        val stop = y - heavy
        if (stop - start > best.second - best.first) best = start to stop
        start = y + 1
      }
    }
    return best
  }
  fun blocked(img: Bitmap): Boolean = (1..9).all { i -> (1..9).all { j ->
    val p = img.getPixel(img.width * i / 10, img.height * j / 10)
    maxOf(Color.red(p), Color.green(p), Color.blue(p)) < 8 } }
  fun detect(img: Bitmap): List<Candle> {
    val (top, bot) = chartArea(img)
    if (bot - top < img.height * .2) return emptyList()
    val out = mutableListOf<Candle>(); val hsv = FloatArray(3)
    val px = IntArray(bot - top)
    var color = 0; val cols = mutableListOf<IntArray>()
    fun flush() {
      if (cols.size >= 3) {
        val hi = cols.minOf { it[0] }; val lo = cols.maxOf { it[1] }
        // body rows: covered by at least half of the candle's columns
        val rows = (hi..lo).filter { y -> cols.count { c -> c.drop(2).contains(y) } * 2 > cols.size }
        if (rows.isNotEmpty()) {
          val a = -rows.first().toDouble(); val b = -rows.last().toDouble()
          out += Candle(if (color > 0) b else a, -hi.toDouble(), -lo.toDouble(), if (color > 0) a else b)
        }
      }
      cols.clear()
    }
    for (x in 0 until (img.width * .9).toInt()) {
      img.getPixels(px, 0, 1, x, top, 1, px.size)
      val g = mutableListOf<Int>(); val r = mutableListOf<Int>()
      px.forEachIndexed { i, p ->
        Color.colorToHSV(p, hsv)
        if (hsv[1] > .5f && hsv[2] > .4f) {
          if (hsv[0] in 90f..170f) g += top + i else if (hsv[0] < 18f || hsv[0] > 340f) r += top + i
        }
      }
      val set = if (g.size >= r.size) g else r
      val now = if (set.isEmpty()) 0 else if (set === g) 1 else -1
      if (now != color) { flush(); color = now }
      if (now != 0) cols += intArrayOf(set.first(), set.last(), *set.toIntArray())
    }
    flush()
    return out
  }
}
