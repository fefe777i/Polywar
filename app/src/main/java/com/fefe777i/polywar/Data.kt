package com.fefe777i.polywar

fun rgb(v: Int): Int = 0xFF000000.toInt() or v

/** Вороги: чисті геометричні фігури. */
enum class ET(val nm: String, val hp: Float, val sp: Float, val r: Float, val dmg: Float, val c: Int, val n: Int, val xp: Int) {
    CHASE("Переслідувач", 8f, 58f, 11f, 8f, rgb(0xFF3B3B), 4, 1),
    ELITE("Елітний", 70f, 50f, 16f, 14f, rgb(0xFF9A1F), 5, 8),
    RUN("Бігун", 4f, 105f, 9f, 6f, rgb(0xFF4FA0), 3, 1),
    BRUTE("Громило", 110f, 32f, 21f, 18f, rgb(0xA8434F), 4, 10),
    SWARM("Рійник", 2f, 72f, 6f, 4f, rgb(0xD4A373), 4, 1),
    HIVE("Вулик", 55f, 28f, 19f, 10f, rgb(0xA8642A), 6, 5),
    DART("Дротик", 14f, 42f, 9f, 10f, rgb(0xF04BFF), 4, 3),
    SHOOT("Вогник", 12f, 40f, 10f, 9f, rgb(0xFFD23F), 0, 3),
    BOSS("Таран", 900f, 30f, 46f, 26f, rgb(0xFF2A4D), 3, 60)
}

enum class PS(val nm: String, val c: Int, val d: String) {
    DMG("Гострота", rgb(0xFF7A5C), "+15% шкоди"),
    SPD("Прудкість", rgb(0x4ADE80), "+10% швидкості"),
    MAG("Магніт", rgb(0xFFC83D), "+35% радіуса збору"),
    HASTE("Поспіх", rgb(0xFF7A5C), "−8% перезарядки"),
    VIT("Життєвість", rgb(0x4D8DFF), "+20 макс. HP"),
    AREA("Розмах", rgb(0xA56BFF), "+12% площі"),
    ARMOR("Броня", rgb(0x4D8DFF), "−8% отриманої шкоди"),
    REGEN("Регенерація", rgb(0x4ADE80), "+0.4 HP/с")
}

enum class WK(val nm: String, val c: Int, val d: String, val pair: PS, val evo: String) {
    BOLT("Розряд", rgb(0xFFC83D), "Б'є у найближчого ворога", PS.HASTE, "Шквал"),
    BLADE("Леза", rgb(0xEEF2FF), "Крутяться навколо тебе", PS.SPD, "Вихор"),
    METEOR("Метеори", rgb(0xFF9A1F), "Удар по площі з міткою", PS.AREA, "Зорепад"),
    CHAIN("Дуга", rgb(0x7FE0FF), "Стрибає між ворогами", PS.DMG, "Грозовий ланцюг"),
    BOOM("Бумеранг", rgb(0xFF4FA0), "Летить і повертається", PS.MAG, "Двійний виток"),
    MINE("Міни", rgb(0xFF5A6E), "Вибухають біля ворогів", PS.ARMOR, "Кластер"),
    NOVA("Імпульс", rgb(0xA56BFF), "Кільце відштовхує і б'є", PS.VIT, "Подвійна хвиля"),
    LASER("Промінь", rgb(0x3DF0C8), "Пробиває ворогів по лінії", PS.HASTE, "Трипромінь"),
    AURA("Аура", rgb(0x4ADE80), "Постійна шкода навколо", PS.MAG, "Вир")
}

fun wDesc(k: WK, l: Int): String = when (k) {
    WK.BOLT -> "${1 + (l shr 1)} снар. · шкода ${6 + 2 * l}"
    WK.BLADE -> "${l + 1} лез · шкода ${3 + 1.5f * l}"
    WK.METEOR -> "${1 + (l shr 1)} метеор. · шкода ${22 + 9 * l}"
    WK.CHAIN -> "${2 + l} стрибків · шкода ${9 + 3 * l}"
    WK.BOOM -> "${1 + (l shr 2)} шт. · шкода ${8 + 3 * l}"
    WK.MINE -> "${1 + (l shr 2)} шт. · шкода ${28 + 10 * l}"
    WK.NOVA -> "радіус ${110 + 12 * l} · шкода ${14 + 5 * l}"
    WK.LASER -> "шкода ${12 + 4 * l}"
    WK.AURA -> "радіус ${55 + 8 * l} · шкода ${2 + 1.2f * l}"
}

class MetaUp(val id: String, val nm: String, val d: String, val max: Int, val cost: Int)

val METAS = listOf(
    MetaUp("dm", "Сила", "+6% шкоди", 5, 40),
    MetaUp("cd", "Темп", "−3% перезарядки", 5, 50),
    MetaUp("hp", "Міцність", "+15 макс. HP", 5, 30),
    MetaUp("ar", "Броня", "−3% отриманої шкоди", 5, 45),
    MetaUp("rg", "Відновлення", "+0.2 HP/с", 3, 60),
    MetaUp("rv", "Друге життя", "Одне воскресіння", 1, 200),
    MetaUp("gd", "Здобич", "+10% золота", 5, 50),
    MetaUp("mg", "Магніт", "+20% збору", 3, 30),
    MetaUp("xp", "Досвід", "+8% досвіду", 5, 45),
    MetaUp("rr", "Реролл", "+1 реролл за забіг", 3, 60),
    MetaUp("sp", "Швидкість", "+4% швидкості", 5, 40),
    MetaUp("sl", "Слот зброї", "+1 слот зброї", 2, 150)
)

class Mode(val name: String, val dur: String, val T: Float)

val MODES = listOf(
    Mode("ШВИДКИЙ ЗАБІГ", "5 ХВ", 300f),
    Mode("ДОВГИЙ ЗАБІГ", "10 ХВ", 600f),
    Mode("БЕЗКІНЕЧНИЙ", "∞", 0f)
)

/** Таблиця появи: (тип, з якої секунди, вага). */
val SPT = listOf(
    Triple(ET.CHASE, 0f, 10f), Triple(ET.RUN, 20f, 4f), Triple(ET.SWARM, 35f, 3f),
    Triple(ET.DART, 50f, 3f), Triple(ET.ELITE, 60f, 1.2f), Triple(ET.SHOOT, 70f, 2.2f),
    Triple(ET.BRUTE, 90f, 2f), Triple(ET.HIVE, 110f, 2f)
)
