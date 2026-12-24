package com.example.foldableui.feature.atlas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val KM_PER_DEGREE = 111.32
private const val STATION_LATITUDE = 34.9858
private const val STATION_LONGITUDE = 135.7588

/** A place on the map, in kilometres to the east and to the south of Kyoto Station. */
internal fun kyoto(latitude: Double, longitude: Double): Offset = Offset(
    x = ((longitude - STATION_LONGITUDE) * KM_PER_DEGREE * cos(STATION_LATITUDE * PI / 180)).toFloat(),
    y = ((STATION_LATITUDE - latitude) * KM_PER_DEGREE).toFloat(),
)

/** The printed sheet, and the distance between its creases. */
internal val mapSheet = Rect(-5.6f, -13.6f, 6.4f, 4.4f)
internal const val FOLD_WIDTH = 2f
internal const val FOLD_HEIGHT = 3f

/** Where today's events are. The plan only names the part of town. */
internal val whereabouts: Map<String, Offset> = mapOf(
    "Machiya" to kyoto(35.0300, 135.7480),
    "Fushimi" to kyoto(34.9671, 135.7727),
    "Nakagyo" to kyoto(35.0050, 135.7649),
    "Okazaki" to kyoto(35.0130, 135.7830),
    "Higashiyama" to kyoto(34.9949, 135.7850),
)

internal val kamo = listOf(
    kyoto(35.1120, 135.7500),
    kyoto(35.0850, 135.7440),
    kyoto(35.0720, 135.7480),
    kyoto(35.0560, 135.7560),
    kyoto(35.0440, 135.7625),
    kyoto(35.0300, 135.7718),
    kyoto(35.0170, 135.7712),
    kyoto(35.0038, 135.7712),
    kyoto(34.9957, 135.7678),
    kyoto(34.9890, 135.7675),
    kyoto(34.9790, 135.7650),
    kyoto(34.9700, 135.7590),
    kyoto(34.9600, 135.7500),
    kyoto(34.9420, 135.7390),
)

internal val takano = listOf(
    kyoto(35.1120, 135.8160),
    kyoto(35.0850, 135.8060),
    kyoto(35.0720, 135.8010),
    kyoto(35.0570, 135.7930),
    kyoto(35.0430, 135.7800),
    kyoto(35.0300, 135.7718),
)

internal val katsura = listOf(
    kyoto(35.0100, 135.6900),
    kyoto(34.9960, 135.7030),
    kyoto(34.9800, 135.7130),
    kyoto(34.9640, 135.7270),
    kyoto(34.9420, 135.7390),
)

/** The railway line that passes Kyoto Station, and the one that turns off it to the south. */
internal val railwayLines = listOf(
    listOf(
        kyoto(34.9560, 135.6900),
        kyoto(34.9790, 135.7280),
        kyoto(34.9858, 135.7450),
        kyoto(34.9858, 135.7690),
        kyoto(34.9920, 135.7850),
        kyoto(34.9900, 135.8300),
    ),
    listOf(
        kyoto(34.9858, 135.7588),
        kyoto(34.9812, 135.7690),
        kyoto(34.9671, 135.7718),
        kyoto(34.9420, 135.7680)
    ),
)

/** The avenues of the old grid, from edge to edge of the part of town that they cross. */
internal val avenueLines: List<Pair<Offset, Offset>> =
    listOf(35.0440, 35.0300, 35.0170, 35.0110, 35.0038, 34.9957, 34.9890, 34.9790)
        .map { kyoto(it, 135.7220) to kyoto(it, 135.7780) } +
            listOf(135.7320, 135.7420, 135.7515, 135.7595, 135.7690, 135.7780)
                .map { kyoto(35.0440, it) to kyoto(34.9720, it) }

private const val LANES = 26

/** The narrow streets in between. */
internal val laneLines: List<Pair<Offset, Offset>> = (0..LANES).flatMap { index ->
    val latitude = 34.9790 + (35.0440 - 34.9790) * index / LANES
    val longitude = 135.7320 + (135.7690 - 135.7320) * index / LANES
    listOf(
        kyoto(latitude, 135.7320) to kyoto(latitude, 135.7690),
        kyoto(35.0440, longitude) to kyoto(34.9790, longitude)
    )
}

/** Palace, castle, shrine and temple grounds, large enough to be seen from above. */
internal val gardens: List<Rect> = listOf(
    Rect(kyoto(35.0296, 135.7593), kyoto(35.0174, 135.7672)),
    Rect(kyoto(35.0162, 135.7462), kyoto(35.0118, 135.7512)),
    Rect(kyoto(35.0510, 135.7598), kyoto(35.0462, 135.7650)),
    Rect(kyoto(35.0172, 135.7800), kyoto(35.0120, 135.7842)),
    Rect(kyoto(35.0050, 135.7786), kyoto(35.0018, 135.7826)),
    Rect(kyoto(34.9826, 135.7458), kyoto(34.9792, 135.7498)),
    Rect(kyoto(34.9888, 135.7410), kyoto(34.9862, 135.7480)),
)

/** A hill, [height] times as high as Daimonji, that levels out after about twice its [spread] in kilometres. */
internal class Hill(val top: Offset, val height: Float, val spread: Float)

internal val hills: List<Hill> = listOf(
    Hill(kyoto(35.0190, 135.8080), 1f, 0.95f),
    Hill(kyoto(35.0380, 135.8230), 1f, 1f),
    Hill(kyoto(35.0060, 135.7990), 0.62f, 0.6f),
    Hill(kyoto(34.9945, 135.7975), 0.58f, 0.56f),
    Hill(kyoto(34.9860, 135.7920), 0.42f, 0.44f),
    Hill(kyoto(34.9680, 135.7850), 0.6f, 0.62f),
    Hill(kyoto(34.9500, 135.7900), 0.5f, 0.62f),
    Hill(kyoto(35.0262, 135.7845), 0.26f, 0.22f),
    Hill(kyoto(35.0690, 135.7740), 0.7f, 0.66f),
    Hill(kyoto(35.0800, 135.7710), 0.9f, 0.7f),
    Hill(kyoto(35.0790, 135.8250), 1f, 1f),
    Hill(kyoto(35.0620, 135.7320), 0.9f, 0.8f),
    Hill(kyoto(35.0780, 135.7180), 1f, 1.1f),
    Hill(kyoto(35.0980, 135.7600), 1f, 1.2f),
    Hill(kyoto(35.1010, 135.7950), 0.9f, 1f),
    Hill(kyoto(35.1020, 135.7200), 0.9f, 1.2f),
    Hill(kyoto(35.0470, 135.7130), 0.85f, 0.85f),
    Hill(kyoto(35.0390, 135.7452), 0.2f, 0.18f),
    Hill(kyoto(35.0210, 135.7140), 0.3f, 0.3f),
    Hill(kyoto(35.0400, 135.6960), 1f, 1f),
)

/** A name printed on the map, turned by [degrees] to run along what it belongs to. */
internal class MapName(val text: String, val at: Offset, val degrees: Float = 0f) {

    /** How much of the ink is left with its [middle] this far down: it fades before it gets under the [statusBar]. */
    fun shareShown(middle: Float, size: Size, statusBar: Float): Float {
        val turn = degrees * PI.toFloat() / 180f
        val reach = (abs(sin(turn)) * size.width + abs(cos(turn)) * size.height) / 2
        return ((middle - reach - statusBar) / size.height).coerceIn(0f, 1f)
    }
}

internal val mapNames: List<MapName> = listOf(
    MapName("Kamo", kyoto(35.0215, 135.7730), 88f),
    MapName("Katsura", kyoto(34.9760, 135.7200), 48f),
    MapName("Imperial Palace", kyoto(35.0237, 135.7632), -90f),
    MapName("Nijo", kyoto(35.0140, 135.7487)),
    MapName("Kyoto Station", kyoto(34.9836, 135.7500)),
    MapName("Daimonji", kyoto(35.0190, 135.8080)),
    MapName("Inari-yama", kyoto(34.9640, 135.7890)),
)
