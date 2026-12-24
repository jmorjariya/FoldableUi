package com.example.foldableui.feature.wallet

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.foldableui.day.long
import com.example.foldableui.day.yen
import com.example.foldableui.ui.components.CapFontScale
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.fold.sevenAcross
import com.example.foldableui.ui.motion.LocalEntrance
import com.example.foldableui.ui.motion.Motion
import com.example.foldableui.ui.motion.entranceProgress
import com.example.foldableui.ui.theme.Orime
import java.time.LocalDate

private val ChartHeight = 148.dp
private val BarWidth = 22.dp
private val BarEnd = CornerRadius(4f)

/** The top of the scale. It leaves room for a number over the tallest bar. */
private const val SCALE_TOP = 15_000f
private const val MUTED = 0.58f
private const val FIRST_BAR = 3
private const val MAX_LABEL_SCALE = 1.5f

/** What was spent on each of the last seven days, against the budget for a day. Tapping one lists its payments. */
@Composable
internal fun WeekChart(
    wallet: WalletState,
    modifier: Modifier = Modifier,
    height: Dp = ChartHeight
) {
    val ink = Orime.sheet.onGroundSoft
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        ChartHeader(wallet, ink)
        Box(Modifier
            .sevenAcross()
            .height(height)) {
            Canvas(Modifier.fillMaxSize()) {
                drawBudget(ink, size.height * (1f - wallet.dailyBudget / SCALE_TOP))
                drawLine(
                    ink.copy(alpha = 0.4f),
                    Offset(0f, size.height),
                    Offset(size.width, size.height),
                    1.dp.toPx()
                )
            }
            Bars(wallet)
        }
        CapFontScale(MAX_LABEL_SCALE) {
            Row(Modifier
                .sevenAcross()
                .clearAndSetSemantics {}) {
                wallet.week.forEach {
                    FittingText(
                        it.long().take(3),
                        Orime.type.small,
                        Modifier.weight(1f),
                        ink,
                        TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartHeader(wallet: WalletState, ink: Color) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        FittingText("This week", Orime.type.title, Modifier.weight(1f))
        Canvas(Modifier
            .width(22.dp)
            .height(2.dp)) { drawBudget(ink, center.y) }
        Text("${wallet.dailyBudget.yen()} a day", color = ink, style = Orime.type.small)
    }
}

@Composable
private fun Bars(wallet: WalletState) {
    Row(Modifier
        .fillMaxSize()
        .selectableGroup()) {
        wallet.week.forEachIndexed { index, date ->
            DayBar(
                index,
                wallet,
                date,
                Modifier.weight(1f)
            ) { wallet.day = date }
        }
    }
}

@Composable
private fun DayBar(
    index: Int,
    wallet: WalletState,
    date: LocalDate,
    modifier: Modifier,
    onChoose: () -> Unit
) {
    val sheet = Orime.sheet
    val isChosen = date == wallet.day
    val spent = wallet.spentOn(date)
    val over = spent - wallet.dailyBudget
    val color by animateColorAsState(
        if (isChosen) sheet.mark else lerp(
            sheet.mark,
            sheet.ground,
            MUTED
        ), Motion.settle(), label = "bar"
    )
    val entrance = LocalEntrance.current
    val share = spent / SCALE_TOP
    Box(
        modifier
            .fillMaxHeight()
            .selectable(isChosen, onClick = onChoose)
            .semantics {
                contentDescription =
                    "${date.long()}, ${spent.yen()}" + if (over > 0) ", ${over.yen()} over budget" else ""
            }
            .drawBehind {
                drawBar(
                    color,
                    size.height * share * entranceProgress(entrance(), FIRST_BAR + index)
                )
            },
    ) {
        val shown by animateFloatAsState(
            if (isChosen) 1f else 0f,
            Motion.settle(),
            label = "number"
        )
        Text(
            text = spent.yen(),
            modifier = Modifier
                .align { label, bar, _ ->
                    IntOffset(
                        (bar.width - label.width) / 2,
                        ((1f - share) * bar.height).toInt() - label.height
                    )
                }
                .wrapContentWidth(unbounded = true)
                .padding(bottom = 4.dp)
                .alpha(shown)
                .background(sheet.ground)
                .padding(horizontal = 3.dp)
                .clearAndSetSemantics {},
            style = Orime.type.small,
            softWrap = false,
        )
    }
}

/** Rounded where the value ends and square where it stands on the baseline. */
private fun DrawScope.drawBar(color: Color, height: Float) {
    if (height < 1f) return
    val end = BarEnd * density
    val bar = Size(BarWidth.toPx(), height)
    val path = Path().apply { addRoundRect(RoundRect(bar.toRect(), topLeft = end, topRight = end)) }
    translate((size.width - bar.width) / 2, size.height - height) { drawPath(path, color) }
}

private fun DrawScope.drawBudget(color: Color, y: Float) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
    drawLine(color, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(), pathEffect = dash)
}
