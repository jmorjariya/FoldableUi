package com.example.foldableui.feature.rooms

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.foldableui.ui.components.PendingAction

internal val HEAT = 16..26

/** Shows two outer walls and looks into every room. */
private const val FIRST_TURN = 0.62f

/** [usual] is the brightness somebody last settled on, which a lamp dimmed down to nothing comes back with. */
@Immutable
data class Lamp(val isOn: Boolean, val brightness: Float, val usual: Float = brightness) {
    /** What really shines: nothing at all while it is off. */
    val light: Float get() = if (isOn) brightness else 0f
}

@Immutable
data class Heater(val isOn: Boolean, val degrees: Int)

@Immutable
data class RoomSettings(val lamp: Lamp, val heater: Heater? = null)

private val leftThisMorning = mapOf(
    Room.Garden to RoomSettings(Lamp(isOn = false, brightness = 0.5f)),
    Room.Bath to RoomSettings(
        Lamp(isOn = false, brightness = 0.7f),
        Heater(isOn = false, degrees = 24)
    ),
    Room.Tatami to RoomSettings(
        Lamp(isOn = true, brightness = 0.85f),
        Heater(isOn = true, degrees = 21)
    ),
    Room.Kitchen to RoomSettings(Lamp(isOn = true, brightness = 0.6f)),
    Room.Front to RoomSettings(
        Lamp(isOn = false, brightness = 0.6f),
        Heater(isOn = false, degrees = 19)
    ),
    Room.Entry to RoomSettings(Lamp(isOn = true, brightness = 0.45f)),
)

/** Every lamp and heater in the house, the room that is chosen, and which way the house is turned. */
@Stable
class RoomsState {

    var settings by mutableStateOf(leftThisMorning)
        private set
    var chosen by mutableStateOf(Room.Tatami)
    var turn by mutableFloatStateOf(FIRST_TURN)

    /** Settings from before everything went off, for as long as nothing has been changed since. */
    var before by mutableStateOf<Map<Room, RoomSettings>?>(null)
        private set
    val switchingOff = PendingAction()

    val current: RoomSettings get() = settings.getValue(chosen)
    val isAnythingOn: Boolean get() = settings.values.any { it.lamp.isOn || it.heater?.isOn == true }
    val lampsOn: Int get() = settings.values.count { it.lamp.isOn }

    val lamps: String
        get() = when (lampsOn) {
            0 -> "All lamps off"
            1 -> "1 lamp on"
            else -> "$lampsOn lamps on"
        }

    val warmth: String
        get() {
            val warm = settings.entries.filter { it.value.heater?.isOn == true }
            val (room, setting) = warm.find { it.key == Room.Tatami } ?: warm.firstOrNull()
            ?: return "and no heater on"
            return "and ${setting.heater?.degrees}° in the ${room.label.lowercase()}"
        }

    fun switchLamp(room: Room, isOn: Boolean) =
        change(room) { it.copy(lamp = it.lamp.copy(isOn = isOn)) }

    /** Dimmed to nothing, a lamp goes off. Called again and again while a finger slides, and [keepBrightness] once it lets go. */
    fun dim(room: Room, brightness: Float) = change(room) {
        val isOn = brightness > 0f
        it.copy(
            lamp = it.lamp.copy(
                isOn = isOn,
                brightness = if (isOn) brightness else it.lamp.usual
            )
        )
    }

    fun keepBrightness(room: Room) =
        change(room) { it.copy(lamp = it.lamp.copy(usual = it.lamp.brightness)) }

    fun switchHeater(room: Room, isOn: Boolean) =
        change(room) { it.copy(heater = it.heater?.copy(isOn = isOn)) }

    fun heat(room: Room, degrees: Int) = change(room) {
        it.copy(heater = it.heater?.copy(isOn = true, degrees = degrees.coerceIn(HEAT)))
    }

    fun everythingOff() {
        before = settings
        settings = settings.mapValues { (_, it) ->
            it.copy(lamp = it.lamp.copy(isOn = false), heater = it.heater?.copy(isOn = false))
        }
    }

    fun undo() {
        settings = before ?: return
        before = null
    }

    private fun change(room: Room, update: (RoomSettings) -> RoomSettings) {
        before = null
        settings = settings + (room to update(settings.getValue(room)))
    }
}
