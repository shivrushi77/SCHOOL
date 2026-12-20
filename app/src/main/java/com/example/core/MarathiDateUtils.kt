package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object MarathiDateUtils {

    val MONTHS_MR = listOf(
        "जानेवारी", "फेब्रुवारी", "मार्च", "एप्रिल", "मे", "जून",
        "जुलै", "ऑगस्ट", "सप्टेंबर", "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर"
    )

    val MONTHS_EN = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    val DAYS_MR = listOf(
        "रविवार", "सोमवार", "मंगळवार", "बुधवार", "गुरुवार", "शुक्रवार", "शनिवार"
    )

    private val MARATHI_DAYS = mapOf(
        1 to "एक", 2 to "दोन", 3 to "तीन", 4 to "चार", 5 to "पाच",
        6 to "सहा", 7 to "सात", 8 to "आठ", 9 to "नऊ", 10 to "दहा",
        11 to "अकरा", 12 to "बारा", 13 to "तेरा", 14 to "चौदा", 15 to "पंधरा",
        16 to "सोळा", 17 to "सतरा", 18 to "अठरा", 19 to "एकोणीस", 20 to "वीस",
        21 to "एकवीस", 22 to "बावीस", 23 to "तेवीस", 24 to "चोवीस", 25 to "पंचवीस",
        26 to "सव्वीस", 27 to "सत्तावीस", 28 to "अठ्ठावीस", 29 to "एकोणतीस", 30 to "तीस",
        31 to "एकतीस"
    )

    private val MARATHI_0_TO_99 = mapOf(
        0 to "", 1 to "एक", 2 to "दोन", 3 to "तीन", 4 to "चार", 5 to "पाच",
        6 to "सहा", 7 to "सात", 8 to "आठ", 9 to "नऊ", 10 to "दहा",
        11 to "अकरा", 12 to "बारा", 13 to "तेरा", 14 to "चौदा", 15 to "पंधरा",
        16 to "सोळा", 17 to "सतरा", 18 to "अठरा", 19 to "एकोणीस", 20 to "वीस",
        21 to "एकवीस", 22 to "बावीस", 23 to "तेवीस", 24 to "चोवीस", 25 to "पंचवीस",
        26 to "सव्वीस", 27 to "सत्तावीस", 28 to "अठ्ठावीस", 29 to "एकोणतीस", 30 to "तीस",
        31 to "एकतीस", 32 to "बत्तीस", 33 to "तेहतीस", 34 to "चौतीस", 35 to "पस्तीस",
        36 to "छत्तीस", 37 to "सदतीस", 38 to "अडतीस", 39 to "एकोणचाळीस", 40 to "चाळीस",
        41 to "एकेचाळीस", 42 to "बेचाळीस", 43 to "त्रेचाळीस", 44 to "चव्वेचाळीस", 45 to "पंचेचाळीस",
        46 to "सेहेचाळीस", 47 to "सत्तेचाळीस", 48 to "अठ्ठेचाळीस", 49 to "एकोणपन्नास", 50 to "पन्नास",
        51 to "एक्कावन्न", 52 to "बावन्न", 53 to "त्रेपन्न", 54 to "चोपन्न", 55 to "पंचावन्न",
        56 to "छप्पन्न", 57 to "सत्तावन्न", 58 to "अठ्ठावन्न", 59 to "एकोणसाठ", 60 to "साठ",
        61 to "एकसष्ठ", 62 to "बासष्ठ", 63 to "त्रेसष्ठ", 64 to "चौसष्ठ", 65 to "पासष्ठ",
        66 to "सहासष्ठ", 67 to "सदुसष्ठ", 68 to "अडुसष्ठ", 69 to "एकोणसत्तर", 70 to "सत्तर",
        71 to "एक्काहत्तर", 72 to "बाहत्तर", 73 to "त्र्याहत्तर", 74 to "चौऱ्याहत्तर", 75 to "पंच्याहत्तर",
        76 to "शहात्तर", 77 to "सत्त्याहत्तर", 78 to "अठ्ठ्याहत्तर", 79 to "एकोणऐंशी", 80 to "ऐंशी",
        81 to "एक्क्याऐंशी", 82 to "ब्याऐंशी", 83 to "त्र्याऐंशी", 84 to "चौऱ्याऐंशी", 85 to "पंच्याऐंशी",
        86 to "शहाऐंशी", 87 to "सत्त्याऐंशी", 88 to "अठ्ठ्याऐंशी", 89 to "एकोणनव्वद", 90 to "नव्वद",
        91 to "एक्क्याण्णव", 92 to "ब्याण्णव", 93 to "त्र्याण्णव", 94 to "चौऱ्याण्णव", 95 to "पंच्याण्णव",
        96 to "शहाण्णव", 97 to "सत्त्याण्णव", 98 to "अठ्ठ्याण्णव", 99 to "नव्व्याण्णव"
    )

    fun yearToMarathiWords(year: Int): String {
        if (year < 1900 || year > 2099) return year.toString()
        if (year == 2000) return "दोन हजार"
        if (year > 2000) {
            val rem = year - 2000
            return "दोन हजार ${MARATHI_0_TO_99[rem].orEmpty()}".trim()
        }
        val rem = year - 1900
        return if (rem == 0) "एकोणीसशे" else "एकोणीसशे ${MARATHI_0_TO_99[rem].orEmpty()}".trim()
    }

    fun convertDDMMYYYYToMarathiWords(ddmmyyyy: String): String {
        val parts = ddmmyyyy.trim().split('/', '-', '.')
        if (parts.size != 3) return ""
        val d = parts[0].toIntOrNull() ?: return ""
        val m = parts[1].toIntOrNull() ?: return ""
        val y = parts[2].toIntOrNull() ?: return ""
        val dayWord = MARATHI_DAYS[d] ?: return ""
        val monthWord = MONTHS_MR.getOrNull(m - 1) ?: return ""
        return "$dayWord $monthWord ${yearToMarathiWords(y)}"
    }

    fun formatIsoToDDMMYYYY(iso: String): String {
        val parts = iso.trim().split('-')
        if (parts.size != 3) return iso
        return "${parts[2].padStart(2, '0')}/${parts[1].padStart(2, '0')}/${parts[0]}"
    }

    fun todayDDMMYYYY(): String =
        SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())

    fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 for Sunday .. 6 for Saturday matching JS Date.getDay() */
    fun dayOfWeekIndex(year: Int, monthZeroBased: Int, day: Int): Int {
        val cal = Calendar.getInstance()
        cal.set(year, monthZeroBased, day)
        return cal.get(Calendar.DAY_OF_WEEK) - 1
    }

    fun weekNumberInMonth(day: Int): Int = ((day - 1) / 7) + 1
}
