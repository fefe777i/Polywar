package com.fefe777i.polywar

import android.graphics.*
import kotlin.math.*

object Pt {
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND }
    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD }
    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; alpha = 210 }
    val dash = DashPathEffect(floatArrayOf(14f, 10f), 0f)
}

fun shade(c: Int, f: Float): Int {
    val t = if (f < 0f) 0 else 255; val p = abs(f)
    val r = Color.red(c); val g = Color.green(c); val b = Color.blue(c)
    return Color.rgb((r + (t - r) * p).toInt(), (g + (t - g) * p).toInt(), (b + (t - b) * p).toInt())
}

class ESpr(val path: Path, val fill: Paint, val line: Paint, val core: Paint)
private val sprites = HashMap<ET, ESpr>()

/** Спрайт ворога: чиста геометрична фігура з градієнтом, контуром і темним ядром. */
private fun spr(t: ET): ESpr = sprites.getOrPut(t) {
    val p = Path(); val r = t.r
    if (t == ET.DART) p.addRect(-r * 1.3f, -r * .6f, r * 1.3f, r * .6f, Path.Direction.CW)
    else if (t.n == 0) p.addCircle(0f, 0f, r, Path.Direction.CW)
    else {
        val rot = if (t == ET.CHASE || t == ET.BRUTE) .785f else 0f
        for (i in 0 until t.n) {
            val a = rot + i * 6.2832f / t.n; val x = cos(a) * r; val y = sin(a) * r
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
    }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    fill.shader = RadialGradient(-r * .3f, -r * .35f, r * 1.4f, intArrayOf(shade(t.c, .55f), t.c, shade(t.c, -.5f)), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
    val line = Paint(Paint.ANTI_ALIAS_FLAG)
    line.style = Paint.Style.STROKE; line.strokeJoin = Paint.Join.ROUND; line.strokeWidth = max(2f, r * .12f); line.color = shade(t.c, -.7f)
    val core = Paint(Paint.ANTI_ALIAS_FLAG); core.color = Color.argb(120, 6, 9, 18)
    ESpr(p, fill, line, core)
}

private val glowCache = HashMap<Int, Paint>()
private fun glowPaint(col: Int): Paint = glowCache.getOrPut(col) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = RadialGradient(0f, 0f, 32f, intArrayOf(col, Color.argb(0, Color.red(col), Color.green(col), Color.blue(col))), null, Shader.TileMode.CLAMP)
    p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    p
}
fun glow(c: Canvas, x: Float, y: Float, size: Float, col: Int) {
    c.save(); c.translate(x, y); val s = size / 64f; c.scale(s, s); c.drawCircle(0f, 0f, 32f, glowPaint(col)); c.restore()
}

private val hexPath = Path(); private val litPath = Path(); private val tmp = Path()
private fun hexAt(p: Path, cx: Float, cy: Float, s: Float) {
    for (i in 0 until 6) {
        val a = .5236f + i * 1.0472f; val x = cx + cos(a) * s; val y = cy + sin(a) * s
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
}
private var plPaint: Paint? = null

fun Game.drawGround(c: Canvas, hw: Float, hh: Float) {
    val s = 51.96f; val w = 90f
    hexPath.reset()
    val r0 = floor((py - hh) / (1.5f * s)).toInt() - 1; val r1 = ceil((py + hh) / (1.5f * s)).toInt() + 1
    for (r in r0..r1) {
        val q0 = floor((px - hw) / w - r / 2f).toInt() - 1; val q1 = ceil((px + hw) / w - r / 2f).toInt() + 1
        for (q in q0..q1) hexAt(hexPath, w * (q + r / 2f), 1.5f * s * r, s * .94f)
    }
    Pt.stroke.shader = null; Pt.stroke.pathEffect = null; Pt.stroke.color = rgb(0x161E36); Pt.stroke.strokeWidth = 2f
    c.drawPath(hexPath, Pt.stroke)
    // підсвітка навколо гравця
    val pr0 = floor((py - 205f) / (1.5f * s)).toInt(); val pr1 = ceil((py + 205f) / (1.5f * s)).toInt()
    Pt.fill.shader = null
    for (r in pr0..pr1) {
        val q0 = floor((px - 205f) / w - r / 2f).toInt(); val q1 = ceil((px + 205f) / w - r / 2f).toInt()
        for (q in q0..q1) {
            val cx = w * (q + r / 2f); val cy = 1.5f * s * r; val d = hypot(cx - px, cy - py)
            if (d > 205f) continue
            litPath.reset(); hexAt(litPath, cx, cy, s * .93f)
            Pt.fill.color = Color.argb((40f * (1f - d / 205f)).toInt(), 61, 240, 200)
            c.drawPath(litPath, Pt.fill)
        }
    }
}

fun Game.drawWorld(c: Canvas) {
    c.drawColor(rgb(0x070A12))
    c.save()
    c.translate(W / 2f, H / 2f); c.scale(vs, vs); c.translate(-px, -py)
    val hw = W / 2f / vs; val hh = H / 2f / vs
    drawGround(c, hw, hh)

    // зони ударів
    for (z in zones) {
        val p = 1f - z.t / z.m
        val col = if (z.pl) rgb(0xFF9A1F) else rgb(0xFF2A4D)
        Pt.fill.shader = null; Pt.fill.color = Color.argb(((if (z.pl) .06f + .2f * p else .1f + .3f * p) * 255f).toInt().coerceIn(0, 255), Color.red(col), Color.green(col), Color.blue(col))
        c.drawCircle(z.x, z.y, z.r, Pt.fill)
        Pt.stroke.color = col; Pt.stroke.strokeWidth = 2.5f; Pt.stroke.pathEffect = if (z.pl) null else Pt.dash
        c.drawCircle(z.x, z.y, z.r, Pt.stroke); Pt.stroke.pathEffect = null
        c.drawCircle(z.x, z.y, z.r * p, Pt.stroke)
    }
    // міни
    for (m in mines) {
        Pt.fill.shader = null; Pt.fill.color = rgb(0x2A1020); c.drawCircle(m.x, m.y, 8f, Pt.fill)
        Pt.stroke.color = rgb(0xFF5A6E); Pt.stroke.strokeWidth = 2f; c.drawCircle(m.x, m.y, 8f, Pt.stroke)
        if (m.arm <= 0f && (t * 4f).toInt() % 2 == 0) { Pt.fill.color = rgb(0xFF5A6E); c.drawCircle(m.x, m.y, 3f, Pt.fill) }
    }
    // лінії ривка
    Pt.stroke.color = Color.argb(190, 255, 60, 90); Pt.stroke.strokeWidth = 2.5f; Pt.stroke.pathEffect = Pt.dash
    for (e in en) if (e.st == 1 && (e.t == ET.DART || e.t == ET.BOSS)) {
        val len = if (e.t == ET.BOSS) 330f else 200f
        c.drawLine(e.x, e.y, e.x + cos(e.da) * len, e.y + sin(e.da) * len, Pt.stroke)
    }
    Pt.stroke.pathEffect = null

    // кристали
    for (g in gems) {
        if (abs(g.x - px) > hw || abs(g.y - py) > hh) continue
        val s = if (g.v > 8) 9f else 5f
        glow(c, g.x, g.y, s * 5f, Color.argb(150, 61, 240, 200))
        tmp.reset(); tmp.moveTo(g.x, g.y - s * 1.5f); tmp.lineTo(g.x + s, g.y); tmp.lineTo(g.x, g.y + s * 1.5f); tmp.lineTo(g.x - s, g.y); tmp.close()
        Pt.fill.shader = null; Pt.fill.color = rgb(0x9FFBE8); c.drawPath(tmp, Pt.fill)
        Pt.stroke.color = rgb(0x118A73); Pt.stroke.strokeWidth = 1.5f; c.drawPath(tmp, Pt.stroke)
    }
    // підбирані предмети
    for (p in picks) {
        val col = when (p.k) { 0 -> rgb(0xFFC83D); 1 -> rgb(0x4D8DFF); else -> rgb(0x4ADE80) }
        val yy = p.y + sin(t * 4f + p.x) * 2f
        glow(c, p.x, yy, 44f, Color.argb(170, Color.red(col), Color.green(col), Color.blue(col)))
        Pt.fill.shader = null; Pt.fill.color = col; c.drawCircle(p.x, yy, 9f, Pt.fill)
        Pt.stroke.color = shade(col, -.5f); Pt.stroke.strokeWidth = 2f; c.drawCircle(p.x, yy, 9f, Pt.stroke)
        Pt.stroke.color = Color.WHITE; Pt.stroke.strokeWidth = 2.5f
        when (p.k) {
            0 -> c.drawCircle(p.x, yy, 4f, Pt.stroke)
            1 -> { c.drawArc(p.x - 4f, yy - 4f, p.x + 4f, yy + 4f, 180f, 180f, false, Pt.stroke); c.drawLine(p.x - 4f, yy, p.x - 4f, yy + 4f, Pt.stroke); c.drawLine(p.x + 4f, yy, p.x + 4f, yy + 4f, Pt.stroke) }
            else -> { c.drawLine(p.x - 4f, yy, p.x + 4f, yy, Pt.stroke); c.drawLine(p.x, yy - 4f, p.x, yy + 4f, Pt.stroke) }
        }
    }
    // вороги: чисті фігури
    for (e in en) {
        if (abs(e.x - px) > hw + 50f || abs(e.y - py) > hh + 50f) continue
        val s = spr(e.t)
        c.save(); c.translate(e.x, e.y)
        val sc = min(1f, e.age * 4f); c.scale(sc, sc)
        if (e.t == ET.RUN || e.t == ET.DART || e.t == ET.BOSS) c.rotate(Math.toDegrees(e.a.toDouble()).toFloat())
        c.drawPath(s.path, s.fill); c.drawPath(s.path, s.line)
        c.save(); c.scale(.5f, .5f); c.drawPath(s.path, s.core); c.restore()
        if (e.f > 0f) c.drawPath(s.path, Pt.white)
        c.restore()
    }
    // аура
    w[WK.AURA]?.let { a ->
        val R = (55f + 8f * a.l + (if (a.evo) 25f else 0f)) * area()
        Pt.fill.shader = null; Pt.fill.color = Color.argb(14, 74, 222, 128); c.drawCircle(px, py, R, Pt.fill)
        Pt.stroke.color = Color.argb((255 * (.2f + .08f * sin(t * 5f))).toInt(), 74, 222, 128); Pt.stroke.strokeWidth = 3f; c.drawCircle(px, py, R, Pt.stroke)
    }
    // імпульси
    for (n in novas) if (n.r > 0f) {
        Pt.stroke.color = Color.argb((255 * (1f - n.r / n.mx)).toInt().coerceIn(0, 255), 165, 107, 255); Pt.stroke.strokeWidth = 8f
        c.drawCircle(n.x, n.y, n.r, Pt.stroke)
    }
    // леза
    w[WK.BLADE]?.let { b ->
        val n = b.l + 1 + (if (b.evo) 2 else 0); val R = bladeR(b)
        Pt.stroke.color = Color.argb(30, 238, 242, 255); Pt.stroke.strokeWidth = 6f; c.drawCircle(px, py, R, Pt.stroke)
        for (i in 0 until n) {
            val a = ang * (if (b.evo) 4.5f else 3f) + i * 6.2832f / n
            val bx = px + cos(a) * R; val by = py + sin(a) * R
            glow(c, bx, by, 40f, Color.argb(200, 238, 242, 255))
            tmp.reset()
            for (k in 0 until 3) { val aa = a + 1.57f + k * 2.0944f; val x = bx + cos(aa) * 11f; val y = by + sin(aa) * 11f; if (k == 0) tmp.moveTo(x, y) else tmp.lineTo(x, y) }
            tmp.close(); Pt.fill.shader = null; Pt.fill.color = Color.WHITE; c.drawPath(tmp, Pt.fill)
        }
    }
    // бумеранги
    for (b in booms) {
        glow(c, b.x, b.y, 46f, Color.argb(200, 255, 79, 160))
        tmp.reset()
        for (k in 0 until 4) { val aa = t * 14f + k * 1.5708f; val x = b.x + cos(aa) * 11f; val y = b.y + sin(aa) * 11f; if (k == 0) tmp.moveTo(x, y) else tmp.lineTo(x, y) }
        tmp.close(); Pt.fill.shader = null; Pt.fill.color = rgb(0xFF9ED0); c.drawPath(tmp, Pt.fill)
    }
    // кулі
    for (s in shots) {
        Pt.stroke.color = Color.argb(140, 255, 200, 61); Pt.stroke.strokeWidth = 6f
        c.drawLine(s.x - s.vx * .05f, s.y - s.vy * .05f, s.x, s.y, Pt.stroke)
        glow(c, s.x, s.y, 24f, Color.argb(230, 255, 210, 90))
        Pt.fill.shader = null; Pt.fill.color = Color.WHITE; c.drawCircle(s.x, s.y, 3.5f, Pt.fill)
    }
    for (b in ebs) {
        glow(c, b.x, b.y, 34f, Color.argb(230, 255, 150, 40))
        Pt.fill.shader = null; Pt.fill.color = rgb(0xFFF3B0); c.drawCircle(b.x, b.y, 5f, Pt.fill)
    }
    // частинки
    Pt.fill.shader = null
    for (p in parts) {
        Pt.fill.color = Color.argb((255 * (p.t / p.m)).toInt().coerceIn(0, 255), Color.red(p.c), Color.green(p.c), Color.blue(p.c))
        c.drawRect(p.x - p.s / 2f, p.y - p.s / 2f, p.x + p.s / 2f, p.y + p.s / 2f, Pt.fill)
    }
    // ефекти
    for (f in fx) {
        val a = (f.t / f.m).coerceIn(0f, 1f)
        when (f.k) {
            0 -> { Pt.stroke.color = Color.argb((255 * a).toInt(), Color.red(f.c), Color.green(f.c), Color.blue(f.c)); Pt.stroke.strokeWidth = 4f; c.drawCircle(f.x, f.y, f.r * (1.3f - .3f * a), Pt.stroke) }
            2 -> {
                Pt.stroke.color = Color.argb((255 * a).toInt(), 61, 240, 200); Pt.stroke.strokeWidth = 14f * a; c.drawLine(f.x, f.y, f.x2, f.y2, Pt.stroke)
                Pt.stroke.color = Color.argb((255 * a).toInt(), 255, 255, 255); Pt.stroke.strokeWidth = 4f * a; c.drawLine(f.x, f.y, f.x2, f.y2, Pt.stroke)
            }
            else -> {
                Pt.stroke.color = Color.argb((255 * a).toInt(), 159, 232, 255); Pt.stroke.strokeWidth = 3f
                tmp.reset(); tmp.moveTo(f.x, f.y)
                for (i in 1..3) tmp.lineTo(f.x + (f.x2 - f.x) * i / 4f + rf(-8f, 8f), f.y + (f.y2 - f.y) * i / 4f + rf(-8f, 8f))
                tmp.lineTo(f.x2, f.y2); c.drawPath(tmp, Pt.stroke)
            }
        }
    }
    // гравець
    glow(c, px, py, 120f, Color.argb(130, 120, 220, 255))
    c.save(); c.translate(px, py)
    var pp = plPaint
    if (pp == null) {
        pp = Paint(Paint.ANTI_ALIAS_FLAG)
        pp.shader = RadialGradient(-4f, -5f, Game.PR * 1.4f, intArrayOf(Color.WHITE, rgb(0xBFEAFF), rgb(0x3AA8FF), rgb(0x1A4FB0)), floatArrayOf(0f, .3f, .7f, 1f), Shader.TileMode.CLAMP)
        plPaint = pp
    }
    pp.alpha = if (inv > 0f && (t * 20f).toInt() % 2 == 1) 110 else 255
    c.drawCircle(0f, 0f, Game.PR, pp)
    Pt.stroke.color = rgb(0x3DF0C8); Pt.stroke.strokeWidth = 2.5f
    for (i in 0 until 3) { val a = Math.toDegrees((ang * 2f + i * 2.094f).toDouble()).toFloat(); c.drawArc(-Game.PR - 8f, -Game.PR - 8f, Game.PR + 8f, Game.PR + 8f, a, 69f, false, Pt.stroke) }
    Pt.fill.shader = null; Pt.fill.color = Color.argb(150, 0, 0, 0); c.drawRect(-20f, Game.PR + 11f, 20f, Game.PR + 16f, Pt.fill)
    Pt.fill.color = if (hp < mh * .3f) rgb(0xFF2A4D) else rgb(0x3DF0C8)
    c.drawRect(-20f, Game.PR + 11f, -20f + 40f * max(0f, hp / mh), Game.PR + 16f, Pt.fill)
    c.restore()
    // шкала боса над ним
    boss?.let { b ->
        Pt.fill.color = Color.argb(150, 0, 0, 0); c.drawRect(b.x - 34f, b.y - b.r - 18f, b.x + 34f, b.y - b.r - 12f, Pt.fill)
        Pt.fill.color = rgb(0xFF2A4D); c.drawRect(b.x - 34f, b.y - b.r - 18f, b.x - 34f + 68f * max(0f, b.hp / b.mh), b.y - b.r - 12f, Pt.fill)
    }
    // цифри шкоди
    Pt.txt.textSize = 12f; Pt.txt.textAlign = Paint.Align.CENTER
    for (n in nums) { Pt.txt.color = Color.argb((255 * min(1f, n.t / .55f * 1.6f)).toInt(), 255, 255, 255); c.drawText(n.v.toString(), n.x, n.y, Pt.txt) }
    c.restore()
}

fun Game.drawHud(c: Canvas) {
    val m = 40f * u
    Pt.fill.shader = null
    Pt.fill.color = rgb(0x1A2240); c.drawRect(0f, 0f, W, 10f * u, Pt.fill)
    Pt.fill.color = rgb(0x3DF0C8); c.drawRect(0f, 0f, W * min(1f, xp.toFloat() / nx), 10f * u, Pt.fill)
    text(c, "РІВ $lv  ♥${max(0, hp.toInt())}", m, 78f * u, 34f * u, INK)
    val left = if (MODES[mode].T > 0f && t < MODES[mode].T) MODES[mode].T - t else t
    text(c, fmtTime(left), W / 2f, 78f * u, 40f * u, INK, Paint.Align.CENTER)
    text(c, kills.toString(), W - 160f * u, 78f * u, 34f * u, RED, Paint.Align.RIGHT)
    cham(c, W - 130f * u, 30f * u, 100f * u, 70f * u, 14f * u, PAN2)
    text(c, "II", W - 80f * u, 78f * u, 34f * u, INK, Paint.Align.CENTER)
    btns.add(Btn(W - 130f * u, 30f * u, 100f * u, 70f * u, 1))
    boss?.let { b ->
        val bw = W * .6f; val bx = (W - bw) / 2f
        text(c, "БОС · ТАРАН", W / 2f, 130f * u, 24f * u, RED, Paint.Align.CENTER)
        Pt.fill.color = rgb(0x3A1530); c.drawRect(bx, 142f * u, bx + bw, 156f * u, Pt.fill)
        Pt.fill.color = RED; c.drawRect(bx, 142f * u, bx + bw * max(0f, b.hp / b.mh), 156f * u, Pt.fill)
    }
    var x = m
    for ((k, s) in w) {
        cham(c, x, H - 130f * u, 110f * u, 80f * u, 12f * u, Color.argb(210, 12, 18, 36))
        text(c, k.nm.substring(0, 1), x + 36f * u, H - 76f * u, 40f * u, k.c, Paint.Align.CENTER)
        text(c, (if (s.evo) "★" else "") + s.l, x + 84f * u, H - 76f * u, 28f * u, INK, Paint.Align.CENTER)
        x += 122f * u
    }
    if (joyId >= 0 && screen == Game.PLAY) {
        var dx = jx - jox; var dy = jy - joy; val l = hypot(dx, dy)
        if (l > joyR) { dx *= joyR / l; dy *= joyR / l }
        Pt.stroke.color = Color.argb(70, 238, 242, 255); Pt.stroke.strokeWidth = 3f * u; c.drawCircle(jox, joy, joyR, Pt.stroke)
        Pt.fill.color = Color.argb(110, 61, 240, 200); c.drawCircle(jox + dx, joy + dy, joyR * .4f, Pt.fill)
    }
    if (ht > 0f) { Pt.fill.color = Color.argb((min(.35f, ht * .8f) * 255).toInt(), 255, 42, 77); c.drawRect(0f, 0f, W, H, Pt.fill) }
}

fun Game.draw(c: Canvas) {
    btns.clear()
    when (screen) {
        Game.MENU -> drawMenu(c)
        Game.UPG -> drawUpg(c)
        else -> {
            drawWorld(c); drawHud(c)
            if (screen == Game.PAUSE) drawPause(c)
            if (screen == Game.LEVEL) drawLevel(c)
            if (screen == Game.OVER) drawOver(c)
        }
    }
}
