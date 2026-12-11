package com.fefe777i.polywar

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import kotlin.math.*

const val PI_F = 3.1415927f

class Enemy(val t: ET, var x: Float, var y: Float, hm: Float, spm: Float, val id: Int) {
    val mh: Float = t.hp * hm
    var hp: Float = mh
    val sp: Float = t.sp * spm
    val r: Float = t.r
    var f = 0f; var age = 0f; var st = 0; var at = 0f; var a = 0f; var da = 0f; var dead = false
}
class Shot(var x: Float, var y: Float, val vx: Float, val vy: Float, var life: Float, val d: Float, var pr: Int) { val h = HashSet<Int>() }
class Gem(var x: Float, var y: Float, var v: Int) { var m = false }
class Zone(val x: Float, val y: Float, val r: Float, var t: Float, val m: Float, val d: Float, val pl: Boolean) { var done = false }
class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var t: Float, val m: Float, val c: Int, val s: Float)
/** k: 0 кільце, 1 блискавка, 2 промінь */
class Fx(val k: Int, val x: Float, val y: Float, val x2: Float, val y2: Float, val r: Float, var t: Float, val m: Float, val c: Int)
class Boom(val a: Float, val d: Float, val dist: Float) { var t = 0f; var hc = 0f; var x = 0f; var y = 0f; val h = HashSet<Int>() }
class Mine(val x: Float, val y: Float, val r: Float, val d: Float) { var arm = .5f; var life = 9f }
class Nova(val x: Float, val y: Float, var r: Float, val mx: Float, val d: Float) { val h = HashSet<Int>() }
class EBullet(var x: Float, var y: Float, val vx: Float, val vy: Float, var t: Float)
/** k: 0 монета, 1 магніт, 2 лікування */
class Pick(var x: Float, var y: Float, val k: Int) { var alive = true }
class Num(var x: Float, var y: Float, val v: Int, var t: Float)
class WState(var l: Int, var cd: Float, var evo: Boolean = false)
class HitLog(val t: Float, val d: Float, val ty: ET)
class Card(val id: String, val name: String, val tag: String, val desc: String, val c: Int, val pips: Int, val apply: () -> Unit)
class Btn(val x: Float, val y: Float, val w: Float, val h: Float, val id: Int)

class Game(val ctx: Context) {
    companion object {
        const val MENU = 0; const val PLAY = 1; const val PAUSE = 2; const val LEVEL = 3; const val OVER = 4; const val UPG = 5
        const val PR = 13f
    }

    val prefs = ctx.getSharedPreferences("polywar", Context.MODE_PRIVATE)
    val rnd = java.util.Random()
    fun rf(a: Float, b: Float) = a + rnd.nextFloat() * (b - a)

    var W = 1080f; var H = 1920f; var vs = 1f; var u = 1f
    var screen = MENU
    var gold = prefs.getInt("gold", 0)
    var sel = 0
    var startW = WK.values()[prefs.getInt("sw", 0).coerceIn(0, WK.values().size - 1)]
    val btns = ArrayList<Btn>()

    // джойстик
    var joyId = -1; var jox = 0f; var joy = 0f; var jx = 0f; var jy = 0f
    var downX = 0f; var downY = 0f
    val joyR: Float get() = 70f * u

    // стан забігу
    var mode = 0; var t = 0f; var kills = 0; var px = 0f; var py = 0f
    var hp = 100f; var mh = 100f; var lv = 1; var xp = 0; var nx = 5; var pend = 0
    var rr = 1; var rv = 0; var inv = 0f; var ang = 0f; var ht = 0f; var cmb = 0; var ct = 0f
    var coins = 0; var boss: Enemy? = null; var won = false; var sc = 0f; var nb = 300f; var uid = 0
    val en = ArrayList<Enemy>(); val shots = ArrayList<Shot>(); val gems = ArrayList<Gem>()
    val zones = ArrayList<Zone>(); val fx = ArrayList<Fx>(); val parts = ArrayList<Particle>()
    val nums = ArrayList<Num>(); val picks = ArrayList<Pick>(); val ebs = ArrayList<EBullet>()
    val booms = ArrayList<Boom>(); val mines = ArrayList<Mine>(); val novas = ArrayList<Nova>()
    val w = LinkedHashMap<WK, WState>()
    val ps = IntArray(PS.values().size)
    val dlog = ArrayList<HitLog>()
    var cards: List<Card> = emptyList()

    // підсумок
    var winRun = false; var earned = 0; var eT = 0; var eK = 0; var eC = 0; var eB = 0; var dieText = ""; var oldBest = 0f

    fun resize(w: Float, h: Float) { W = w; H = h; vs = min(w, h) / 520f; u = w / 1080f }
    fun meta(id: String) = prefs.getInt("m_$id", 0)
    fun save() { prefs.edit().putInt("gold", gold).putInt("sw", startW.ordinal).apply() }

    @Suppress("DEPRECATION")
    fun buzz(ms: Long) {
        try {
            val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) else v.vibrate(ms)
        } catch (ex: Exception) {}
    }

    fun autoPause() { if (screen == PLAY) screen = PAUSE }
    fun back(): Boolean = when (screen) {
        PLAY -> { screen = PAUSE; true }
        PAUSE -> { screen = PLAY; true }
        UPG, OVER -> { screen = MENU; true }
        LEVEL -> true
        else -> false
    }

    // ---------- множники ----------
    fun dmgM() = (1f + .15f * ps[PS.DMG.ordinal]) * (1f + .06f * meta("dm"))
    fun cdM() = 0.92f.pow(ps[PS.HASTE.ordinal]) * (1f - .03f * meta("cd"))
    fun area() = 1f + .12f * ps[PS.AREA.ordinal]
    fun magR() = 85f * (1f + .35f * ps[PS.MAG.ordinal]) * (1f + .2f * meta("mg"))
    fun bladeR(s: WState) = (66f + (if (s.evo) 22f else 0f) + s.l * 3f) * area()

    // ---------- старт ----------
    fun startRun(m: Int) {
        mode = m; sel = m; t = 0f; kills = 0; px = 0f; py = 0f
        mh = 100f + 15f * meta("hp"); hp = mh; lv = 1; xp = 0; nx = 5; pend = 0
        rr = 1 + meta("rr"); rv = meta("rv"); inv = 0f; ang = 0f; ht = 0f; cmb = 0; ct = 0f
        coins = 0; boss = null; won = false; sc = 0f; nb = if (MODES[m].T > 0f) MODES[m].T else 150f
        en.clear(); shots.clear(); gems.clear(); zones.clear(); fx.clear(); parts.clear(); nums.clear()
        picks.clear(); ebs.clear(); booms.clear(); mines.clear(); novas.clear(); dlog.clear()
        w.clear(); w[startW] = WState(1, .3f)
        ps.fill(0); joyId = -1
        screen = PLAY
    }

    fun addEnemy(ty: ET, x: Float, y: Float): Enemy {
        val hm = if (ty == ET.BOSS) 1f + t / 400f else 1f + t / 90f
        val e = Enemy(ty, x, y, hm, 1f + min(t / 600f, .4f), ++uid)
        e.at = if (ty == ET.BOSS) 2.5f else rf(1f, 2.5f)
        en.add(e)
        if (ty == ET.BOSS) boss = e
        return e
    }

    fun spawn() {
        val a = rf(0f, 6.2832f); val d = max(W, H) / vs * .6f + 50f
        val x = px + cos(a) * d; val y = py + sin(a) * d
        var tot = 0f
        for (s in SPT) if (t >= s.second) tot += s.third
        var r = rnd.nextFloat() * tot
        var ty = ET.CHASE
        for (s in SPT) { if (t < s.second) continue; r -= s.third; if (r <= 0f) { ty = s.first; break } }
        if (ty == ET.SWARM) repeat(6) { addEnemy(ET.SWARM, x + rf(-30f, 30f), y + rf(-30f, 30f)) } else addEnemy(ty, x, y)
    }

    fun burst(x: Float, y: Float, c: Int, n: Int, sp: Float) {
        if (parts.size > 300) return
        repeat(n) {
            val a = rf(0f, 6.2832f); val v = rf(.3f, 1f) * sp; val tt = .45f + rf(0f, .35f)
            parts.add(Particle(x, y, cos(a) * v, sin(a) * v, tt, tt, c, rf(2f, 4.2f)))
        }
    }

    fun hit(e: Enemy, d: Float, q: Boolean = false) {
        if (e.dead) return
        e.hp -= d; e.f = .08f
        if (!q) {
            burst(e.x, e.y, e.t.c, 2, 100f)
            if (nums.size < 24) nums.add(Num(e.x + rf(-8f, 8f), e.y - e.r, d.roundToInt(), .55f))
        }
        if (e.hp <= 0f) kill(e)
    }

    fun kill(e: Enemy) {
        e.dead = true; kills++
        gems.add(Gem(e.x, e.y, ceil(e.t.xp * (1f + .08f * meta("xp"))).toInt()))
        val big = e.t == ET.BOSS
        burst(e.x, e.y, e.t.c, if (big) 50 else if (e.t == ET.BRUTE || e.t == ET.ELITE) 18 else 8, if (big) 280f else 160f)
        fx.add(Fx(0, e.x, e.y, 0f, 0f, e.r + 12f, .28f, .28f, e.t.c))
        if (big) { boss = null; if (MODES[mode].T > 0f) won = true }
        if (e.t == ET.ELITE) {
            val r = rnd.nextFloat()
            picks.add(Pick(e.x, e.y, if (r < .4f) 0 else if (r < .7f) 1 else 2))
        } else if (rnd.nextFloat() < .015f) picks.add(Pick(e.x, e.y, 0))
        if (e.t == ET.HIVE && en.size < 240) repeat(4) { addEnemy(ET.SWARM, e.x + rf(-14f, 14f), e.y + rf(-14f, 14f)) }
    }

    fun hurt(d0: Float, ty: ET) {
        val d = d0 * max(.2f, 1f - .08f * ps[PS.ARMOR.ordinal] - .03f * meta("ar"))
        hp -= d; inv = .5f; ht = .45f
        dlog.add(HitLog(t, d, ty)); buzz(25)
    }

    fun nearest(x: Float, y: Float, maxd: Float, skip: List<Enemy>?): Enemy? {
        var b: Enemy? = null; var bd = maxd * maxd
        for (i in 0 until en.size) {
            val e = en[i]
            if (e.dead || (skip != null && skip.contains(e))) continue
            val dx = e.x - x; val dy = e.y - y; val q = dx * dx + dy * dy
            if (q < bd) { bd = q; b = e }
        }
        return b
    }

    // ---------- зброя ----------
    fun fire(k: WK, s: WState, dt: Float) {
        val dm = dmgM(); val L = s.l; val ev = s.evo
        s.cd -= dt
        if (k == WK.BLADE) {
            if (s.cd > 0f) return
            s.cd = .3f
            val n = L + 1 + (if (ev) 2 else 0); val R = bladeR(s)
            for (i in 0 until n) {
                val a = ang * (if (ev) 4.5f else 3f) + i * 6.2832f / n
                val bx = px + cos(a) * R; val by = py + sin(a) * R
                for (j in 0 until en.size) {
                    val e = en[j]
                    if (!e.dead && hypot(e.x - bx, e.y - by) < e.r + 11f) hit(e, (3f + 1.5f * L) * dm * (if (ev) 1.4f else 1f))
                }
            }
            return
        }
        if (k == WK.AURA) {
            if (s.cd > 0f) return
            s.cd = .35f
            val R = (55f + 8f * L + (if (ev) 25f else 0f)) * area()
            for (j in 0 until en.size) {
                val e = en[j]
                if (!e.dead && hypot(e.x - px, e.y - py) < R + e.r) hit(e, (2f + 1.2f * L) * dm * (if (ev) 1.5f else 1f), true)
            }
            return
        }
        if (s.cd > 0f) return
        when (k) {
            WK.BOLT -> {
                val t0 = nearest(px, py, 440f, null)
                if (t0 == null) { s.cd = .1f; return }
                s.cd = .75f * cdM() * (if (ev) .7f else 1f)
                val n = 1 + (L shr 1) + (if (ev) 2 else 0); val b = atan2(t0.y - py, t0.x - px)
                for (i in 0 until n) {
                    val a = b + (i - (n - 1) / 2f) * .16f
                    shots.add(Shot(px, py, cos(a) * 420f, sin(a) * 420f, 1.3f, (6f + 2f * L) * dm * (if (ev) 1.5f else 1f), (if (L >= 3) 1 else 0) + (if (ev) 2 else 0)))
                }
            }
            WK.METEOR -> {
                s.cd = 2.4f * cdM() * (if (ev) .6f else 1f)
                val n = 1 + (L shr 1) + (if (ev) 2 else 0)
                for (i in 0 until n) {
                    val t0 = nearest(px + rf(-80f, 80f), py + rf(-80f, 80f), 380f, null)
                    val zx = t0?.x ?: (px + rf(-150f, 150f)); val zy = t0?.y ?: (py + rf(-150f, 150f))
                    zones.add(Zone(zx, zy, (45f + 4f * L + (if (ev) 18f else 0f)) * area(), .7f, .7f, (22f + 9f * L) * dm, true))
                }
            }
            WK.CHAIN -> {
                val t0 = nearest(px, py, 340f, null)
                if (t0 == null) { s.cd = .1f; return }
                s.cd = 1.5f * cdM() * (if (ev) .8f else 1f)
                var cx = px; var cy = py; var c: Enemy? = t0
                val hs = ArrayList<Enemy>(); val j = 2 + L + (if (ev) 3 else 0)
                var i = 0
                while (i < j) {
                    val cur = c ?: break
                    hit(cur, (9f + 3f * L) * dm * (if (ev) 1.4f else 1f))
                    fx.add(Fx(1, cx, cy, cur.x, cur.y, 0f, .18f, .18f, 0))
                    hs.add(cur); cx = cur.x; cy = cur.y
                    c = nearest(cx, cy, 180f, hs); i++
                }
            }
            WK.BOOM -> {
                s.cd = 1.7f * cdM() * (if (ev) .7f else 1f)
                val t0 = nearest(px, py, 380f, null)
                val a = if (t0 != null) atan2(t0.y - py, t0.x - px) else rf(0f, 6.28f)
                val n = 1 + (L shr 2) + (if (ev) 1 else 0)
                for (i in 0 until n) booms.add(Boom(a + (i - (n - 1) / 2f) * .5f, (8f + 3f * L) * dm * (if (ev) 1.4f else 1f), (190f + 15f * L) * area()))
            }
            WK.MINE -> {
                s.cd = 2f * cdM()
                val n = 1 + (L shr 2) + (if (ev) 1 else 0)
                for (i in 0 until n) if (mines.size < 8) mines.add(Mine(px + rf(-20f, 20f), py + rf(-20f, 20f), (55f + 4f * L) * area() * (if (ev) 1.3f else 1f), (28f + 10f * L) * dm))
            }
            WK.NOVA -> {
                s.cd = 3.2f * cdM() * (if (ev) .75f else 1f)
                for (i in 0 until (if (ev) 2 else 1)) novas.add(Nova(px, py, if (i == 1) -70f else 0f, (110f + 12f * L) * area(), (14f + 5f * L) * dm))
            }
            WK.LASER -> {
                val t0 = nearest(px, py, 380f, null)
                if (t0 == null) { s.cd = .1f; return }
                s.cd = 2.3f * cdM() * (if (ev) .7f else 1f)
                val b = atan2(t0.y - py, t0.x - px); val n = if (ev) 3 else 1; val len = 400f
                for (i in 0 until n) {
                    val a = b + (i - (n - 1) / 2f) * .25f; val ux = cos(a); val uy = sin(a)
                    for (j in 0 until en.size) {
                        val e = en[j]; if (e.dead) continue
                        val rx = e.x - px; val ry = e.y - py; val p = rx * ux + ry * uy
                        if (p < 0f || p > len) continue
                        if (abs(rx * uy - ry * ux) < e.r + 9f) hit(e, (12f + 4f * L) * dm)
                    }
                    fx.add(Fx(2, px, py, px + ux * len, py + uy * len, 0f, .2f, .2f, 0))
                }
            }
            else -> {}
        }
    }

    // ---------- оновлення ----------
    fun update(dt: Float) {
        if (screen != PLAY) return
        t += dt; ang += dt; inv -= dt; ht -= dt; ct -= dt
        if (ct <= 0f) cmb = 0
        var vx = 0f; var vy = 0f
        if (joyId >= 0) {
            var dx = jx - jox; var dy = jy - joy
            val l = hypot(dx, dy); val R = joyR
            if (l > R) { jox += dx * (1f - R / l); joy += dy * (1f - R / l); dx *= R / l; dy *= R / l }
            vx = dx / R; vy = dy / R
        }
        val sp = 140f * (1f + .1f * ps[PS.SPD.ordinal]) * (1f + .04f * meta("sp"))
        px += vx * sp * dt; py += vy * sp * dt
        hp = min(mh, hp + (.4f * ps[PS.REGEN.ordinal] + .2f * meta("rg")) * dt)

        sc += dt * min(1.2f + t / 28f, 9f)
        if (en.size >= 230) sc = min(sc, 1f)
        while (sc >= 1f && en.size < 230) { spawn(); sc -= 1f }
        if (t >= nb) { addEnemy(ET.BOSS, px + max(W, H) / vs * .5f, py); nb = if (MODES[mode].T > 0f) 1e9f else nb + 150f }

        for (i in 0 until en.size) {
            val e = en[i]; if (e.dead) continue
            e.age += dt
            val dx = px - e.x; val dy = py - e.y; val d = max(.001f, hypot(dx, dy))
            e.a = atan2(dy, dx)
            var ux = dx / d; var uy = dy / d; var s = e.sp
            when (e.t) {
                ET.DART -> {
                    e.at -= dt
                    if (e.st == 0) { if (e.at <= 0f) { e.st = 1; e.at = .6f; e.da = e.a } }
                    else if (e.st == 1) { s = 0f; if (e.at <= 0f) { e.st = 2; e.at = .45f } }
                    else { ux = cos(e.da); uy = sin(e.da); s = 430f; if (e.at <= 0f) { e.st = 0; e.at = 2.2f } }
                }
                ET.SHOOT -> {
                    e.at -= dt
                    if (d < 170f) { ux = -ux; uy = -uy; s *= .8f } else if (d < 230f) s = 0f
                    if (e.at <= 0f && d < 460f) { e.at = 2.4f; ebs.add(EBullet(e.x, e.y, cos(e.a) * 130f, sin(e.a) * 130f, 5f)) }
                }
                ET.BOSS -> {
                    e.at -= dt
                    if (e.st == 0) { if (e.at <= 0f) { e.st = 1; e.at = .9f; e.da = e.a } }
                    else if (e.st == 1) { s = 0f; if (e.at > .35f) e.da = e.a; if (e.at <= 0f) { e.st = 2; e.at = .5f } }
                    else {
                        ux = cos(e.da); uy = sin(e.da); s = 640f
                        if (e.at <= 0f) {
                            e.st = 0; val h2 = e.hp < e.mh * .5f; e.at = if (h2) 1.2f else 2.2f
                            zones.add(Zone(e.x, e.y, 100f, .5f, .5f, 20f, false))
                            if (h2) repeat(3) { addEnemy(ET.CHASE, e.x + rf(-50f, 50f), e.y + rf(-50f, 50f)) }
                        }
                    }
                }
                else -> {}
            }
            e.x += ux * s * dt; e.y += uy * s * dt
            if (e.f > 0f) e.f -= dt
            if (d < e.r + PR - 2f && inv <= 0f && e.age > .3f) hurt(e.t.dmg, e.t)
        }
        // розштовхування ворогів
        val n = en.size
        for (i in 0 until n) {
            val a = en[i]; if (a.dead) continue
            for (j in i + 1 until n) {
                val b = en[j]; if (b.dead) continue
                val rr2 = a.r + b.r - 2f; val dx = b.x - a.x
                if (dx > rr2 || dx < -rr2) continue
                val dy = b.y - a.y
                if (dy > rr2 || dy < -rr2) continue
                val d = max(.001f, hypot(dx, dy))
                if (d < rr2) {
                    val p = (rr2 - d) * .5f / d
                    if (a.t != ET.BOSS) { a.x -= dx * p; a.y -= dy * p }
                    if (b.t != ET.BOSS) { b.x += dx * p; b.y += dy * p }
                }
            }
        }
        for ((k, s) in w) fire(k, s, dt)

        for (s in shots) {
            s.x += s.vx * dt; s.y += s.vy * dt; s.life -= dt
            for (i in 0 until en.size) {
                val e = en[i]
                if (e.dead || s.h.contains(e.id)) continue
                val dx = e.x - s.x; val dy = e.y - s.y; val rr2 = e.r + 5f
                if (dx * dx + dy * dy < rr2 * rr2) {
                    hit(e, s.d); s.h.add(e.id)
                    if (s.pr-- <= 0) { s.life = 0f; break }
                }
            }
        }
        for (b in booms) {
            b.t += dt; b.hc -= dt
            val ph = sin(PI_F * b.t / 1.5f)
            b.x = px + cos(b.a) * b.dist * ph; b.y = py + sin(b.a) * b.dist * ph
            if (b.hc <= 0f) { b.hc = .4f; b.h.clear() }
            for (i in 0 until en.size) {
                val e = en[i]
                if (!e.dead && !b.h.contains(e.id) && hypot(e.x - b.x, e.y - b.y) < e.r + 14f) { hit(e, b.d); b.h.add(e.id) }
            }
        }
        for (m in mines) {
            m.arm -= dt; m.life -= dt
            if (m.arm <= 0f && nearest(m.x, m.y, 26f, null) != null) { m.life = 0f; zones.add(Zone(m.x, m.y, m.r, 0f, .01f, m.d, true)) }
        }
        for (nv in novas) {
            nv.r += 300f * dt
            if (nv.r > 0f) for (i in 0 until en.size) {
                val e = en[i]
                if (e.dead || nv.h.contains(e.id)) continue
                val dx = e.x - nv.x; val dy = e.y - nv.y; val d = max(.001f, hypot(dx, dy))
                if (abs(d - nv.r) < e.r + 14f) {
                    hit(e, nv.d); nv.h.add(e.id)
                    if (e.t != ET.BOSS) { e.x += dx / d * 34f; e.y += dy / d * 34f }
                }
            }
        }
        for (b in ebs) {
            b.x += b.vx * dt; b.y += b.vy * dt; b.t -= dt
            if (hypot(b.x - px, b.y - py) < PR + 6f) {
                b.t = 0f; if (inv <= 0f) hurt(9f, ET.SHOOT)
                burst(b.x, b.y, rgb(0xFFD23F), 5, 100f)
            }
        }
        for (z in zones) {
            z.t -= dt
            if (z.t <= 0f && !z.done) {
                z.done = true
                if (z.pl) {
                    for (i in 0 until en.size) { val e = en[i]; if (!e.dead && hypot(e.x - z.x, e.y - z.y) < z.r + e.r) hit(e, z.d) }
                    burst(z.x, z.y, rgb(0xFF9A1F), 18, 240f)
                } else if (hypot(px - z.x, py - z.y) < z.r + PR && inv <= 0f) hurt(z.d, ET.BOSS)
                fx.add(Fx(0, z.x, z.y, 0f, 0f, z.r, .35f, .35f, if (z.pl) rgb(0xFF9A1F) else rgb(0xFF2A4D)))
            }
        }
        val mr = magR()
        for (g in gems) {
            val dx = px - g.x; val dy = py - g.y; val d = max(.001f, hypot(dx, dy))
            if (d < mr || g.m) { g.m = true; g.x += dx / d * 340f * dt; g.y += dy / d * 340f * dt }
            if (d < 16f) { xp += g.v; g.v = 0; cmb++; ct = .6f }
        }
        for (p in picks) {
            val dx = px - p.x; val dy = py - p.y; val d = max(.001f, hypot(dx, dy))
            if (d < mr * .6f) { p.x += dx / d * 260f * dt; p.y += dy / d * 260f * dt }
            if (d < 24f) {
                when (p.k) {
                    0 -> coins++
                    1 -> for (g in gems) g.m = true
                    else -> hp = min(mh, hp + mh * .25f)
                }
                burst(p.x, p.y, rgb(0xFFFFFF), 8, 160f); p.alive = false
            }
        }
        for (p in parts) { p.x += p.vx * dt; p.y += p.vy * dt; val k = max(0f, 1f - 4f * dt); p.vx *= k; p.vy *= k; p.t -= dt }
        for (nm in nums) { nm.y -= 34f * dt; nm.t -= dt }
        for (f in fx) f.t -= dt

        gems.removeAll { it.v <= 0 }; picks.removeAll { !it.alive }; en.removeAll { it.dead }
        shots.removeAll { it.life <= 0f }; zones.removeAll { it.done }; parts.removeAll { it.t <= 0f }
        nums.removeAll { it.t <= 0f }; ebs.removeAll { it.t <= 0f }; booms.removeAll { it.t >= 1.5f }
        mines.removeAll { it.life <= 0f }; novas.removeAll { it.r >= it.mx }; fx.removeAll { it.t <= 0f }

        while (xp >= nx) { xp -= nx; lv++; nx = (nx * 1.3f + 3f).toInt(); pend++ }
        if (hp <= 0f) {
            if (rv > 0) {
                rv--; hp = mh * .5f; inv = 2f
                for (e in en) if (e.t != ET.BOSS && hypot(e.x - px, e.y - py) < 240f) e.dead = true
                burst(px, py, rgb(0xFFC83D), 30, 300f)
                fx.add(Fx(0, px, py, 0f, 0f, 240f, .5f, .5f, rgb(0xFFC83D)))
            } else { endRun(false); return }
        }
        if (won) { endRun(true); return }
        if (pend > 0) openCards()
    }

    // ---------- рівень ----------
    fun openCards() {
        val L = ArrayList<Card>(); val slots = 4 + meta("sl")
        for (k in WK.values()) {
            val s = w[k]
            if (s == null) {
                if (w.size < slots) L.add(Card("w" + k.name, k.nm, "НОВЕ!", k.d + ". " + wDesc(k, 1), k.c, 0) { w[k] = WState(1, .3f) })
            } else if (s.l < 5) {
                L.add(Card("w" + k.name, k.nm, "ЗБРОЯ", wDesc(k, s.l) + " → " + wDesc(k, s.l + 1), k.c, s.l) { s.l++ })
            } else if (!s.evo && ps[k.pair.ordinal] > 0) {
                L.add(Card("w" + k.name, "★ " + k.evo, "ЕВОЛЮЦІЯ", k.nm + " + " + k.pair.nm, rgb(0xA56BFF), 5) { s.evo = true })
            }
        }
        for (p in PS.values()) {
            val l = ps[p.ordinal]
            if (l < 5) L.add(Card("p" + p.name, p.nm, if (l == 0) "НОВЕ!" else "ПАСИВКА", p.d, p.c, l) {
                ps[p.ordinal] = l + 1
                if (p == PS.VIT) { mh += 20f; hp += 20f }
            })
        }
        L.add(Card("heal", "Лікування", "", "+40% HP", rgb(0x4ADE80), 0) { hp = min(mh, hp + mh * .4f) })
        L.shuffle(rnd)
        cards = L.take(3)
        screen = LEVEL
    }

    fun chooseCard(i: Int) {
        if (i >= cards.size) return
        cards[i].apply()
        pend--
        if (pend > 0) openCards() else screen = PLAY
    }

    fun reroll() { if (rr > 0) { rr--; openCards() } }

    // ---------- кінець ----------
    fun endRun(win: Boolean) {
        winRun = win
        val gm = 1f + .1f * meta("gd")
        eT = (t * .3f * gm).toInt(); eK = (kills * .05f * gm).toInt(); eC = (coins * 3f * gm).toInt()
        eB = if (win) (100f * gm).toInt() else 0
        earned = eT + eK + eC + eB; gold += earned
        oldBest = prefs.getFloat("rt$mode", 0f)
        val e = prefs.edit().putInt("gold", gold)
        if (t > oldBest) e.putFloat("rt$mode", t)
        if (kills > prefs.getInt("rk$mode", 0)) e.putInt("rk$mode", kills)
        if (lv > prefs.getInt("rl$mode", 0)) e.putInt("rl$mode", lv)
        if (earned > prefs.getInt("rg$mode", 0)) e.putInt("rg$mode", earned)
        e.apply()
        dieText = ""
        if (!win && dlog.isNotEmpty()) {
            val last = dlog[dlog.size - 1]; var sum = 0f
            val cnt = LinkedHashMap<ET, Int>()
            for (h in dlog) if (h.t > t - 3f) { sum += h.d; cnt[h.ty] = (cnt[h.ty] ?: 0) + 1 }
            dieText = "Вбито: " + last.ty.nm + "\nОстанні 3 с: −" + sum.roundToInt() + " HP · " + cnt.entries.joinToString(", ") { it.key.nm + " ×" + it.value }
        }
        buzz(if (win) 60L else 120L)
        screen = OVER
    }

    fun buy(i: Int) {
        val m = METAS[i]; val l = meta(m.id); val c = m.cost * (l + 1)
        if (l >= m.max || gold < c) return
        gold -= c
        prefs.edit().putInt("m_" + m.id, l + 1).putInt("gold", gold).apply()
    }
}
