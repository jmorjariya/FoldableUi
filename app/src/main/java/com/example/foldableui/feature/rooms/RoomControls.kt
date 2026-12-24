package com.example.foldableui.feature.rooms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.foldableui.R
import com.example.foldableui.ui.components.FittingText
import com.example.foldableui.ui.components.FlapSwitch
import com.example.foldableui.ui.components.PaperButton
import com.example.foldableui.ui.components.PleatSlider
import com.example.foldableui.ui.motion.Replacing
import com.example.foldableui.ui.theme.Orime
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
internal fun RoomTitle(rooms: RoomsState, modifier: Modifier = Modifier) {
    Replacing(rooms.chosen.label, modifier) {
        FittingText(
            it,
            Orime.type.title,
            Modifier.semantics { heading() })
    }
}

/** The switch and the slider work the same lamp: sliding it down to nothing switches it off. */
@Composable
internal fun LampControl(rooms: RoomsState, modifier: Modifier = Modifier) {
    val lamp = rooms.current.lamp
    val percent = (lamp.light * 100).roundToInt()
    Column(modifier) {
        val icon = if (lamp.isOn) R.drawable.ic_lightbulb_fill else R.drawable.ic_lightbulb
        ControlRow(icon, "Lamp", if (lamp.isOn) "$percent%" else "off") {
            FlapSwitch(lamp.isOn, { rooms.switchLamp(rooms.chosen, it) }, "Lamp")
        }
        PleatSlider(
            value = lamp.light,
            onValueChange = { rooms.dim(rooms.chosen, it) },
            label = "Brightness",
            valueText = "$percent percent",
            onValueChangeFinished = { rooms.keepBrightness(rooms.chosen) },
        )
    }
}

/** Rooms without a heater keep the dial, at rest, so that nothing moves from room to room. */
@Composable
internal fun HeaterControl(rooms: RoomsState, modifier: Modifier = Modifier) {
    val heater = rooms.current.heater
    Column(modifier) {
        val state = if (heater == null) "none" else if (heater.isOn) "on" else "off"
        ControlRow(R.drawable.ic_mode_heat, "Heater", state) {
            FlapSwitch(
                heater?.isOn == true,
                { rooms.switchHeater(rooms.chosen, it) },
                "Heater",
                enabled = heater != null
            )
        }
        HeatDial(heater, { rooms.heat(rooms.chosen, it) })
    }
}

@Composable
private fun ControlRow(icon: Int, name: String, state: String, switch: @Composable () -> Unit) {
    val sheet = Orime.sheet
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            Modifier.size(24.dp),
            tint = sheet.onGround
        )
        Text(name, style = Orime.type.heading)
        Replacing(state, Modifier.weight(1f)) {
            Text(
                it,
                color = sheet.onGroundSoft,
                style = Orime.type.label
            )
        }
        switch()
    }
}

/** Every lamp at once, for pages with room to spare. */
@Composable
internal fun AllLamps(rooms: RoomsState, modifier: Modifier = Modifier) {
    Column(modifier) {
        FittingText("Every lamp", Orime.type.title, Modifier.semantics { heading() })
        Room.entries.forEach { room ->
            val lamp = rooms.settings.getValue(room).lamp
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(room.label, Modifier.weight(1f), style = Orime.type.body)
                FlapSwitch(
                    lamp.isOn,
                    { rooms.switchLamp(room, it) },
                    "Lamp in the ${room.label.lowercase()}"
                )
            }
        }
    }
}

/** Switches everything off, and then offers to bring it all back until something else is changed. */
@Composable
internal fun EverythingOffButton(rooms: RoomsState, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val canBringBack = rooms.before != null
    PaperButton(
        text = if (canBringBack) "Bring everything back" else "Everything off",
        onClick = {
            if (canBringBack) rooms.undo() else scope.launch { rooms.switchingOff.perform(rooms::everythingOff) }
        },
        modifier = modifier.fillMaxWidth(),
        phase = rooms.switchingOff.phase,
        icon = if (canBringBack) R.drawable.ic_undo else R.drawable.ic_power_settings_new,
        enabled = canBringBack || rooms.isAnythingOn,
    )
}
