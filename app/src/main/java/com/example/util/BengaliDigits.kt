package com.example.util

private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

fun Int.toBengaliDigits(): String = toString().toBengaliDigits()

fun Long.toBengaliDigits(): String = toString().toBengaliDigits()

fun formatReadingDuration(totalSeconds: Long, emptyLabel: String = "এখনও শুরু হয়নি"): String {
    if (totalSeconds <= 0L) return emptyLabel
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours.toBengaliDigits()} ঘণ্টা ${minutes.toBengaliDigits()} মিনিট"
        hours > 0L -> "${hours.toBengaliDigits()} ঘণ্টা"
        minutes > 0L -> "${minutes.toBengaliDigits()} মিনিট"
        else -> "${seconds.toBengaliDigits()} সেকেন্ড"
    }
}

fun String.toBengaliDigits(): String = buildString(length) {
    for (ch in this@toBengaliDigits) {
        if (ch in '0'..'9') {
            append(BENGALI_DIGITS[ch - '0'])
        } else {
            append(ch)
        }
    }
}

fun String.bengaliToAsciiDigits(): String = buildString(length) {
    for (ch in this@bengaliToAsciiDigits) {
        val idx = BENGALI_DIGITS.indexOf(ch)
        if (idx >= 0) {
            append(('0' + idx))
        } else {
            append(ch)
        }
    }
}

fun formatChapterBadge(orderIndex: Int): String {
    val num = orderIndex + 1
    val padded = if (num < 10) "0$num" else "$num"
    return padded.toBengaliDigits()
}

/**
 * Natural alphanumeric comparator that handles both ASCII (0-9) and Bengali (০-৯) digits,
 * so "Chapter 2.pdf" sorts before "Chapter 10.pdf" and "অধ্যায় ২.pdf" before "অধ্যায় ১০.pdf".
 */
val NaturalNameComparator = Comparator<String> { a, b ->
    val s1 = a.bengaliToAsciiDigits().lowercase()
    val s2 = b.bengaliToAsciiDigits().lowercase()
    var i = 0
    var j = 0
    while (i < s1.length && j < s2.length) {
        val c1 = s1[i]
        val c2 = s2[j]
        if (c1.isDigit() && c2.isDigit()) {
            var n1End = i
            while (n1End < s1.length && s1[n1End].isDigit()) n1End++
            var n2End = j
            while (n2End < s2.length && s2[n2End].isDigit()) n2End++
            val num1 = s1.substring(i, n1End).trimStart('0').ifEmpty { "0" }
            val num2 = s2.substring(j, n2End).trimStart('0').ifEmpty { "0" }
            if (num1.length != num2.length) return@Comparator num1.length - num2.length
            val cmp = num1.compareTo(num2)
            if (cmp != 0) return@Comparator cmp
            // Tie-break by leading zeros length
            val lenDiff = (n1End - i) - (n2End - j)
            if (lenDiff != 0) return@Comparator lenDiff
            i = n1End
            j = n2End
        } else {
            if (c1 != c2) return@Comparator c1.compareTo(c2)
            i++
            j++
        }
    }
    s1.length - s2.length
}
