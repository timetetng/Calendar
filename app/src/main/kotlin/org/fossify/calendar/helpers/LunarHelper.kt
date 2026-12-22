package org.fossify.calendar.helpers

import android.util.LruCache
import com.nlf.calendar.Lunar
import com.nlf.calendar.Solar

object LunarHelper {
    enum class LabelType {
        HOLIDAY, JIEQI, DAY
    }

    data class LunarLabel(val text: String, val type: LabelType)

    private val cache = LruCache<String, LunarLabel>(512)

    private val SOLAR_FESTIVALS = setOf("元旦节", "劳动节", "国庆节")
    private val LUNAR_FESTIVALS = setOf("春节", "除夕", "元宵节", "龙头节", "端午节", "七夕节", "中秋节", "重阳节", "腊八节")
    private val OTHER_FESTIVALS = mapOf("中元节" to "中元节", "祭灶日" to "小年")
    private val RENAMED = mapOf("元旦节" to "元旦", "龙头节" to "龙抬头")

    // 节日 > 节气 > 农历日
    fun getLabel(dayCode: String): LunarLabel? {
        if (dayCode.length < 8) {
            return null
        }
        cache.get(dayCode)?.let { return it }
        val label = try {
            val year = dayCode.substring(0, 4).toInt()
            val month = dayCode.substring(4, 6).toInt()
            val day = dayCode.substring(6, 8).toInt()
            compute(Solar.fromYmd(year, month, day))
        } catch (e: Exception) {
            return null
        }
        cache.put(dayCode, label)
        return label
    }

    private fun compute(solar: Solar): LunarLabel {
        val lunar = solar.lunar

        val festival = getFestivalName(solar, lunar)
        if (festival != null) {
            return LunarLabel(festival, LabelType.HOLIDAY)
        }

        val jieQi = lunar.jieQi
        if (jieQi.isNotEmpty()) {
            val type = if (jieQi == "清明") LabelType.HOLIDAY else LabelType.JIEQI
            return LunarLabel(jieQi, type)
        }

        val dayText = if (lunar.month < 0) "闰${lunar.dayInChinese}" else lunar.dayInChinese
        return LunarLabel(dayText, LabelType.DAY)
    }

    private fun getFestivalName(solar: Solar, lunar: Lunar): String? {
        val lunarFestival = lunar.festivals.firstOrNull { it in LUNAR_FESTIVALS }
        if (lunarFestival != null) {
            return RENAMED[lunarFestival] ?: lunarFestival
        }

        val solarFestival = solar.festivals.firstOrNull { it in SOLAR_FESTIVALS }
        if (solarFestival != null) {
            return RENAMED[solarFestival] ?: solarFestival
        }

        return lunar.otherFestivals.firstNotNullOfOrNull { OTHER_FESTIVALS[it] }
    }
}
