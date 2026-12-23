package com.example.foldableui.day

import java.util.Locale

/** 14208 as 14,208 */
fun Int.grouped(): String = String.format(Locale.UK, "%,d", this)

/** 4470 as ¥4,470 */
fun Int.yen(): String = "¥${grouped()}"
