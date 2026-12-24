package com.example.foldableui.feature.wallet

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.foldableui.R
import com.example.foldableui.day.Day
import java.time.LocalDate

/** Where the money is kept. */
enum class Purse(val label: String, val detail: String) {
    Transit("Transit card", "For trains and buses"),
    Cash("Cash", "In the paper envelope"),
    Travel("Travel card", "Ends in 4417"),
}

enum class PaymentKind(@param:DrawableRes val icon: Int) {
    Transport(R.drawable.ic_train),
    Coffee(R.drawable.ic_local_cafe),
    Groceries(R.drawable.ic_shopping_basket),
    Meal(R.drawable.ic_restaurant),
    Craft(R.drawable.ic_palette),
    Shop(R.drawable.ic_storefront),
    Temple(R.drawable.ic_temple_buddhist),
}

@Immutable
data class Payment(
    val date: LocalDate,
    val title: String,
    val amount: Int,
    val kind: PaymentKind,
    val from: Purse
)

/** Seven days of spending in yen, up to lunchtime today. Five payments each, so that no day leaves a gap under its list. */
internal val weekOfPayments: List<Payment> = listOf(
    paid(13, "Bus day ticket", 1_100, PaymentKind.Transport, Purse.Transit),
    paid(13, "Soba in Demachi", 1_340, PaymentKind.Meal, Purse.Cash),
    paid(13, "Groceries", 2_480, PaymentKind.Groceries),
    paid(13, "Bathhouse", 510, PaymentKind.Shop, Purse.Cash),
    paid(13, "A cup with a chip in it", 1_810, PaymentKind.Craft),

    paid(14, "Bus to Ohara and back", 1_120, PaymentKind.Transport, Purse.Transit),
    paid(14, "Indigo dyeing", 6_800, PaymentKind.Craft),
    paid(14, "Lunch in Ohara", 1_650, PaymentKind.Meal, Purse.Cash),
    paid(14, "Pickles, three kinds", 930, PaymentKind.Groceries, Purse.Cash),
    paid(14, "Dinner", 1_400, PaymentKind.Meal),

    paid(15, "Breakfast", 880, PaymentKind.Coffee),
    paid(15, "Nijo Castle", 1_300, PaymentKind.Temple, Purse.Cash),
    paid(15, "Bookshop", 2_130, PaymentKind.Shop),
    paid(15, "Bus", 230, PaymentKind.Transport, Purse.Transit),
    paid(15, "Groceries", 770, PaymentKind.Groceries),

    paid(16, "Coffee", 520, PaymentKind.Coffee),
    paid(16, "Stamps", 1_100, PaymentKind.Shop, Purse.Cash),
    paid(16, "Bus", 230, PaymentKind.Transport, Purse.Transit),
    paid(16, "Bathhouse", 510, PaymentKind.Shop, Purse.Cash),
    paid(16, "Groceries", 1_620, PaymentKind.Groceries),

    paid(17, "Paper from Kurotani", 4_400, PaymentKind.Craft),
    paid(17, "Trains", 420, PaymentKind.Transport, Purse.Transit),
    paid(17, "Lunch", 1_180, PaymentKind.Meal),
    paid(17, "Coffee", 520, PaymentKind.Coffee),
    paid(17, "Groceries", 1_930, PaymentKind.Groceries),

    paid(18, "Lunch", 1_180, PaymentKind.Meal),
    paid(18, "Melon bread", 280, PaymentKind.Coffee, Purse.Cash),
    paid(18, "A small kitchen knife", 4_800, PaymentKind.Craft),
    paid(18, "Subway", 440, PaymentKind.Transport, Purse.Transit),
    paid(18, "Dinner with Leif", 5_900, PaymentKind.Meal),

    paid(19, "Train to Inari", 150, PaymentKind.Transport, Purse.Transit),
    paid(19, "Charm from the summit", 680, PaymentKind.Temple, Purse.Cash),
    paid(19, "Coffee", 520, PaymentKind.Coffee),
    paid(19, "Nishiki Market", 2_360, PaymentKind.Groceries),
    paid(19, "Miso and sansho", 820, PaymentKind.Groceries, Purse.Cash),
)

private fun paid(
    day: Int,
    title: String,
    amount: Int,
    kind: PaymentKind,
    from: Purse = Purse.Travel
) =
    Payment(Day.date.withDayOfMonth(day), title, amount, kind, from)
