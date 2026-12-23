package com.example.foldableui.day

import java.util.Locale

/** 14208 as 14,208 */
fun Int.grouped(): String = String.format(Locale.UK, "%,d", this)

/** 284 seconds as 4:44 */
fun Int.asClock(): String = "%d:%02d".format(Locale.UK, this / 60, this % 60)

/** 4470 as ¥4,470 */
fun Int.yen(): String = "¥${grouped()}"
