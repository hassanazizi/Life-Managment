package com.example.ui

import java.util.Calendar
import java.util.TimeZone

object JalaliHelper {
    private val PERS_MONTHS = arrayOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    private val FA_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(text: String): String {
        return text.map { char ->
            if (char in '0'..'9') FA_DIGITS[char - '0'] else char
        }.joinToString("")
    }

    fun getJalaliDateString(timestamp: Long, showMonthName: Boolean = false): String {
        val calendar = Calendar.getInstance(TimeZone.getDefault())
        calendar.timeInMillis = timestamp
        
        val gy = calendar.get(Calendar.YEAR)
        val gm = calendar.get(Calendar.MONTH) + 1
        val gd = calendar.get(Calendar.DAY_OF_MONTH)

        // Algorithm
        var jy = gy - 621
        var jm = 0
        var jd = 0
        
        val gDaysInMonth = intArrayOf(0, 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        val gLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        if (gLeap) {
            gDaysInMonth[2] = 29
        }
        
        var gDayNo = gd
        for (i in 1 until gm) {
            gDayNo += gDaysInMonth[i]
        }
        
        val jDayNo = if (gDayNo > 79) {
            gDayNo - 79
        } else {
            val prevYearLeap = ((gy - 1) % 4 == 0 && (gy - 1) % 100 != 0) || ((gy - 1) % 400 == 0)
            val daysInYear = if (prevYearLeap) 366 else 365
            jy -= 1
            daysInYear + gDayNo - 79
        }
        
        if (jDayNo <= 186) {
            jm = 1 + (jDayNo - 1) / 31
            jd = 1 + (jDayNo - 1) % 31
        } else {
            jm = 7 + (jDayNo - 187) / 30
            jd = 1 + (jDayNo - 187) % 30
        }

        return if (showMonthName) {
            val monthName = PERS_MONTHS.getOrElse(jm - 1) { "" }
            toPersianDigits("$jd $monthName $jy")
        } else {
            val formattedMonth = String.format("%02d", jm)
            val formattedDay = String.format("%02d", jd)
            toPersianDigits("$jy/$formattedMonth/$formattedDay")
        }
    }

    fun getJalaliDateTimeString(timestamp: Long): String {
        val datePart = getJalaliDateString(timestamp, showMonthName = true)
        val calendar = Calendar.getInstance(TimeZone.getDefault())
        calendar.timeInMillis = timestamp
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val timePart = String.format("%02d:%02d", hour, minute)
        return "$datePart - ${toPersianDigits(timePart)}"
    }
}
