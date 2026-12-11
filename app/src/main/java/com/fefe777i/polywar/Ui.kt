package com.fefe777i.polywar

import android.graphics.*
import android.view.MotionEvent
import kotlin.math.*

val BG = rgb(0x080B14); val PAN = rgb(0x121A2E); val PAN2 = rgb(0x1A2440)
val TEAL = rgb(0x3DF0C8); val GOLD = rgb(0xFFC83D); val RED = rgb(0xFF5A6E); val DIM = rgb(0x8D97B8); val INK = rgb(0xEEF2FF)
private val chPath = Path()

fun fmtTime(s: Float): String { val v = max(0, s.toInt()); return String.format("%02d:%02d", v / 60, v % 60) }

fun Game.text(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, align: Paint.Align = Paint.Align.LEFT) {
    Pt.txt.textSize = size; Pt.txt.color = color; Pt.txt.textAlign = align; c.drawText(s, x, y, Pt.txt)
}

fun Game.cham(c: Canvas, x: Float, y: Float, w: Float, h: Float, cut: Float, color: Int, stroke: Int = 0, sw: Float = 0f) {
    chPath.reset(); chPath.moveTo(x, y); chPath.lineTo(x + w - cut, y); chPath.lineTo(x + w, y + cut); chPath.lineTo(x + w, y + h); chPath.lineTo(x, y + h); chPath.close()
    Pt.fill.shader = null; Pt.fill.color = color; c.drawPath(chPath, Pt.fill)
    if (sw > 0f) { Pt.stroke.pathEffect = null; Pt.stroke.color = stroke; Pt.stroke.strokeWidth = sw; c.drawPath(chPath, Pt.stroke) }
}

fun Game.button(c: Canvas, x: Float, y: Float, w: Float, h: Float, label: String, bg: Int, fg: Int, id: Int, size: Float) {
    cham(c, x, y, w, h, h * .18f, bg)
    text(c, label, x + w / 2f, y + h / 2f + size * .35f, size, fg, Paint.Align.CENTER)
    btns.add(Btn(x, y, w, h, id))
}

fun Game.pips(c: Canvas, x: Float, y: Float, filled: Int, color: Int) {
    for (i in 0 until 5) {
        chPath.reset(); val cx = x + i * 26f * u; val s = 9f * u
        chPath.moveTo(cx, y - s); chPath.lineTo(cx + s, y); chPath.lineTo(cx, y + s); chPath.lineTo(cx - s, y); chPath.close()
        Pt.fill.shader = null
        if (i < filled) { Pt.fill.color = color; c.drawPath(chPath, Pt.fill) }
        else { Pt.stroke.pathEffect = null; Pt.stroke.color = color; Pt.stroke.strokeWidth = 2f * u; c.drawPath(chPath, Pt.stroke) }
    }
}

fun Game.drawMenu(c: Canvas) {
    c.drawColor(BG)
    val m = 48f * u; var y = 100f * u
    Pt.fill.shader = null; Pt.fill.color = Color.WHITE; c.drawCircle(m + 14f * u, y - 14f * u, 14f * u, Pt.fill)
    text(c, "POLYWAR", m + 44f * u, y, 58f * u, INK)
    cham(c, W - m - 230f * u, y - 62f * u, 230f * u, 74f * u, 14f * u, PAN)
    text(c, "◉ $gold", W - m - 115f * u, y - 12f * u, 40f * u, GOLD, Paint.Align.CENTER)
    y = 200f * u
    val tw = (W - 2f * m - 20f * u) / 3f
    for (i in 0 until 3) {
        val x = m + i * (tw + 10f * u)
        cham(c, x, y, tw, 84f * u, 0f, PAN)
        text(c, listOf("Швидкий", "Довгий", "Безкінечний")[i], x + tw / 2f, y + 52f * u, 28f * u, if (i == sel) INK else DIM, Paint.Align.CENTER)
        if (i == sel) { Pt.fill.color = GOLD; c.drawRect(x, y + 78f * u, x + tw, y + 84f * u, Pt.fill) }
        btns.add(Btn(x, y, tw, 84f * u, 10 + i))
    }
    y = 320f * u
    val md = MODES[sel]
    cham(c, m, y, W - 2f * m, 470f * u, 26f * u, PAN, rgb(0xC28A2E), 4f * u)
    text(c, md.name, m + 30f * u, y + 80f * u, 48f * u, INK)
    cham(c, W - m - 200f * u, y + 36f * u, 170f * u, 56f * u, 0f, PAN2)
    text(c, "◷ " + md.dur, W - m - 115f * u, y + 76f * u, 28f * u, DIM, Paint.Align.CENTER)
    // босс
    cham(c, m + 30f * u, y + 120f * u, 130f * u, 130f * u, 0f, rgb(0x0B0F1C), rgb(0x8A2A4A), 6f * u)
    chPath.reset(); val bcx = m + 95f * u; val bcy = y + 185f * u
    for (k in 0 until 3) { val a = k * 2.0944f - 1.5708f; val px2 = bcx + cos(a) * 40f * u; val py2 = bcy + sin(a) * 40f * u; if (k == 0) chPath.moveTo(px2, py2) else chPath.lineTo(px2, py2) }
    chPath.close(); Pt.fill.color = rgb(0xFF2A4D); c.drawPath(chPath, Pt.fill)
    text(c, "БОС", m + 190f * u, y + 170f * u, 26f * u, DIM)
    text(c, "Таран", m + 190f * u, y + 222f * u, 52f * u, INK)
    val rt = prefs.getFloat("rt$sel", 0f)
    val tiles = listOf("Рекорд" to (if (rt > 0f) fmtTime(rt) else "—"), "Вбито" to prefs.getInt("rk$sel", 0).toString(), "Рівень" to prefs.getInt("rl$sel", 0).toString(), "Золото" to prefs.getInt("rg$sel", 0).toString())
    val cw = (W - 2f * m - 60f * u - 12f * u) / 2f
    for (i in 0 until 4) {
        val x = m + 30f * u + (i % 2) * (cw + 12f * u); val yy = y + 290f * u + (i / 2) * 82f * u
        cham(c, x, yy, cw, 70f * u, 0f, rgb(0x0B1120))
        text(c, tiles[i].first, x + 16f * u, yy + 44f * u, 24f * u, DIM)
        text(c, tiles[i].second, x + cw - 16f * u, yy + 46f * u, 32f * u, if (i == 3) GOLD else INK, Paint.Align.RIGHT)
    }
    y = 820f * u
    cham(c, m, y + 8f * u, W - 2f * m, 150f * u, 30f * u, rgb(0x22B896))
    button(c, m, y, W - 2f * m, 150f * u, "▶  ГРАТИ", TEAL, rgb(0x05201A), 13, 62f * u)
    y = 1030f * u
    text(c, "НАСТУПНИЙ ЗАБІГ", m, y, 26f * u, DIM)
    cham(c, m, y + 20f * u, W - 2f * m, 140f * u, 24f * u, PAN, startW.c, 3f * u)
    text(c, "Початкова зброя · натисни, щоб змінити", m + 30f * u, y + 72f * u, 24f * u, DIM)
    text(c, startW.nm, m + 30f * u, y + 130f * u, 48f * u, startW.c)
    btns.add(Btn(m, y + 20f * u, W - 2f * m, 140f * u, 14))
    y = 1250f * u
    text(c, "ПРОГРЕС", m, y, 26f * u, DIM)
    button(c, m, y + 20f * u, W - 2f * m, 130f * u, "Покращення", PAN2, GOLD, 15, 42f * u)
}

fun Game.drawUpg(c: Canvas) {
    c.drawColor(BG)
    val m = 48f * u
    button(c, m, 90f * u, 100f * u, 90f * u, "‹", PAN, INK, 16, 60f * u)
    text(c, "Покращення", m + 130f * u, 150f * u, 52f * u, INK)
    cham(c, W - m - 220f * u, 100f * u, 220f * u, 74f * u, 14f * u, PAN)
    text(c, "◉ $gold", W - m - 110f * u, 150f * u, 38f * u, GOLD, Paint.Align.CENTER)
    val cw = (W - 2f * m - 16f * u) / 2f
    for ((i, mu) in METAS.withIndex()) {
        val x = m + (i % 2) * (cw + 16f * u); val y = 230f * u + (i / 2) * 170f * u
        val l = meta(mu.id); val cost = mu.cost * (l + 1); val off = l >= mu.max || gold < cost
        cham(c, x, y, cw, 154f * u, 20f * u, if (off) rgb(0x0F1526) else PAN, if (off) DIM else GOLD, 3f * u)
        text(c, mu.nm + " $l/${mu.max}", x + 20f * u, y + 52f * u, 30f * u, if (off) DIM else INK)
        text(c, mu.d, x + 20f * u, y + 92f * u, 24f * u, DIM)
        text(c, if (l >= mu.max) "макс" else "◉ $cost", x + 20f * u, y + 134f * u, 28f * u, GOLD)
        btns.add(Btn(x, y, cw, 154f * u, 20 + i))
    }
}

fun Game.dim(c: Canvas, a: Int) { Pt.fill.shader = null; Pt.fill.color = Color.argb(a, 6, 9, 18); c.drawRect(0f, 0f, W, H, Pt.fill) }

fun Game.drawPause(c: Canvas) {
    dim(c, 200); val m = 120f * u
    text(c, "ПАУЗА", W / 2f, 700f * u, 88f * u, INK, Paint.Align.CENTER)
    button(c, m, 800f * u, W - 2f * m, 140f * u, "ДАЛІ", TEAL, rgb(0x05201A), 2, 50f * u)
    button(c, m, 970f * u, W - 2f * m, 120f * u, "В меню", PAN2, INK, 3, 40f * u)
}

fun Game.drawLevel(c: Canvas) {
    dim(c, 225); val m = 48f * u
    chPath.reset(); val cx = W / 2f; val cy = 300f * u
    for (k in 0 until 6) { val a = k * 1.0472f; val x = cx + cos(a) * 64f * u; val y = cy + sin(a) * 58f * u; if (k == 0) chPath.moveTo(x, y) else chPath.lineTo(x, y) }
    chPath.close(); Pt.fill.shader = null; Pt.fill.color = rgb(0x4D8DFF); c.drawPath(chPath, Pt.fill)
    text(c, lv.toString(), cx, cy + 24f * u, 70f * u, Color.WHITE, Paint.Align.CENTER)
    text(c, "НОВИЙ РІВЕНЬ", cx, 470f * u, 66f * u, INK, Paint.Align.CENTER)
    text(c, "Обери одну", cx, 520f * u, 32f * u, DIM, Paint.Align.CENTER)
    for ((i, cd) in cards.withIndex()) {
        val y = 570f * u + i * 270f * u
        cham(c, m, y, W - 2f * m, 250f * u, 30f * u, PAN, cd.c, 4f * u)
        cham(c, m + 24f * u, y + 40f * u, 110f * u, 110f * u, 16f * u, Color.argb(40, 255, 255, 255))
        text(c, cd.name.replace("★ ", "").substring(0, 1), m + 79f * u, y + 118f * u, 60f * u, cd.c, Paint.Align.CENTER)
        if (cd.tag.isNotEmpty()) {
            cham(c, m + 160f * u, y + 28f * u, (cd.tag.length * 19f + 30f) * u, 42f * u, 0f, if (cd.tag == "НОВЕ!") TEAL else if (cd.tag == "ЕВОЛЮЦІЯ") rgb(0x7D4BFF) else rgb(0x242E4D))
            text(c, cd.tag, m + 175f * u, y + 60f * u, 24f * u, if (cd.tag == "НОВЕ!") rgb(0x05201A) else INK)
        }
        text(c, cd.name, m + 160f * u, y + 118f * u, 44f * u, INK)
        text(c, cd.desc, m + 160f * u, y + 168f * u, 28f * u, DIM)
        pips(c, W - m - 150f * u, y + 55f * u, cd.pips, cd.c)
        btns.add(Btn(m, y, W - 2f * m, 250f * u, 41 + i))
    }
    val ry = 570f * u + cards.size * 270f * u + 10f * u
    button(c, W / 2f - 220f * u, ry, 440f * u, 110f * u, "⟳ Перекинути ($rr)", if (rr > 0) PAN2 else rgb(0x0F1526), if (rr > 0) INK else DIM, 44, 36f * u)
}

fun Game.drawOver(c: Canvas) {
    dim(c, 235); val m = 48f * u
    text(c, fmtTime(t), W / 2f, 280f * u, 170f * u, if (winRun) TEAL else Color.WHITE, Paint.Align.CENTER)
    text(c, if (winRun) "ПЕРЕМОГА · ТАРАН ПОКОНАНО" else "ПРОЖИТО", W / 2f, 340f * u, 30f * u, DIM, Paint.Align.CENTER)
    val cw = (W - 2f * m - 16f * u) / 2f
    cham(c, m, 390f * u, cw, 120f * u, 16f * u, PAN); text(c, kills.toString(), m + 24f * u, 455f * u, 50f * u, INK); text(c, "Вбито", m + 24f * u, 495f * u, 24f * u, DIM)
    cham(c, m + cw + 16f * u, 390f * u, cw, 120f * u, 16f * u, PAN); text(c, lv.toString(), m + cw + 40f * u, 455f * u, 50f * u, INK); text(c, "Досягнуто рівня", m + cw + 40f * u, 495f * u, 24f * u, DIM)
    var y = 540f * u
    if (dieText.isNotEmpty()) {
        cham(c, m, y, W - 2f * m, 150f * u, 0f, rgb(0x3A1D2C), rgb(0x8A2A4A), 2f * u)
        val ls = dieText.split("\n")
        text(c, ls[0], m + 24f * u, y + 58f * u, 36f * u, INK)
        if (ls.size > 1) text(c, ls[1], m + 24f * u, y + 108f * u, 22f * u, DIM)
        y += 175f * u
    }
    cham(c, m, y, W - 2f * m, 190f * u, 30f * u, rgb(0x2A2A30), rgb(0xC28A2E), 4f * u)
    text(c, "ЗАРОБЛЕНО ЗОЛОТА", m + 30f * u, y + 52f * u, 26f * u, GOLD)
    text(c, "◉ +$earned", m + 30f * u, y + 150f * u, 84f * u, GOLD)
    y += 215f * u
    val chips = ArrayList<String>(); chips.add("Час +$eT"); chips.add("Вбивства +$eK"); chips.add("Монети +$eC"); if (eB > 0) chips.add("Бос +$eB")
    var cx = m
    for (s in chips) { val wd = (s.length * 17f + 34f) * u; cham(c, cx, y, wd, 56f * u, 0f, rgb(0x2A2A30)); text(c, s, cx + 17f * u, y + 38f * u, 26f * u, GOLD); cx += wd + 10f * u }
    y += 100f * u
    button(c, m, y, W - 2f * m, 140f * u, "⟳  ЩЕ ЗАБІГ", TEAL, rgb(0x05201A), 45, 52f * u)
    button(c, m, y + 160f * u, W - 2f * m, 100f * u, "Додому", PAN, DIM, 3, 38f * u)
}

fun Game.btnAt(x: Float, y: Float): Btn? {
    for (i in btns.indices.reversed()) { val b = btns[i]; if (x >= b.x && x <= b.x + b.w && y >= b.y && y <= b.y + b.h) return b }
    return null
}

fun Game.onBtn(id: Int) {
    when (id) {
        1 -> if (screen == Game.PLAY) screen = Game.PAUSE
        2 -> screen = Game.PLAY
        3 -> screen = Game.MENU
        10, 11, 12 -> sel = id - 10
        13 -> startRun(sel)
        14 -> { startW = WK.values()[(startW.ordinal + 1) % WK.values().size]; save() }
        15 -> screen = Game.UPG
        16 -> screen = Game.MENU
        in 20..31 -> buy(id - 20)
        41, 42, 43 -> chooseCard(id - 41)
        44 -> reroll()
        45 -> startRun(mode)
    }
}

fun Game.touch(e: MotionEvent) {
    val i = e.actionIndex
    when (e.actionMasked) {
        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
            val x = e.getX(i); val y = e.getY(i)
            if (screen == Game.PLAY) {
                val b = btnAt(x, y)
                if (b != null) onBtn(b.id)
                else if (joyId < 0) { joyId = e.getPointerId(i); jox = x; joy = y; jx = x; jy = y }
            } else { downX = x; downY = y }
        }
        MotionEvent.ACTION_MOVE -> {
            for (k in 0 until e.pointerCount) if (e.getPointerId(k) == joyId) { jx = e.getX(k); jy = e.getY(k) }
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
            if (e.getPointerId(i) == joyId) joyId = -1
            if (screen != Game.PLAY && e.actionMasked == MotionEvent.ACTION_UP) {
                val b = btnAt(e.getX(i), e.getY(i))
                if (b != null) onBtn(b.id)
            }
        }
    }
}
