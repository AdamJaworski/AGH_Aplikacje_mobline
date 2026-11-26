package com.example.apkmoblineprojekt.ui.places

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apkmoblineprojekt.R
import com.example.apkmoblineprojekt.data.model.CUSTOM_CATEGORY_MAX_LENGTH
import com.example.apkmoblineprojekt.data.model.Place
import com.example.apkmoblineprojekt.data.model.PlaceKind
import com.example.apkmoblineprojekt.ui.theme.BliskoColors
import com.example.apkmoblineprojekt.ui.theme.BliskoText

/**
 * Dodawanie / edycja zapisanego miejsca: nazwa, adres i etykiety. Etykiety wybiera się z listy
 * [labelChoices] (gotowe + własne, już użyte) albo dopisuje własną.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaceEditDialog(
    initial: Place,
    labelChoices: List<String>,
    onDismiss: () -> Unit,
    onSave: (Place) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var address by rememberSaveable { mutableStateOf(initial.address) }
    var labels by rememberSaveable { mutableStateOf(initial.labels) }
    var customLabel by rememberSaveable { mutableStateOf("") }

    fun isSelected(label: String) = labels.any { it.equals(label, ignoreCase = true) }
    fun toggle(label: String) {
        labels = if (isSelected(label)) labels.filterNot { it.equals(label, ignoreCase = true) } else labels + label
    }
    fun addCustom() {
        val label = customLabel.trim().take(CUSTOM_CATEGORY_MAX_LENGTH)
        if (label.isEmpty()) return
        // „rodzina” → istniejąca „Rodzina”, żeby nie mnożyć wariantów tej samej etykiety.
        val existing = (labelChoices + labels).firstOrNull { it.equals(label, ignoreCase = true) } ?: label
        if (!isSelected(existing)) labels = labels + existing
        customLabel = ""
    }

    // Wybrane etykiety spoza listy (np. dopiero co dopisane) też pokazujemy jako chipy.
    val chips = (labelChoices + labels).distinctBy { it.lowercase() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BliskoColors.Card,
        title = {
            Text(
                stringResource(if (initial.id == 0L) R.string.place_dialog_new else R.string.place_dialog_edit),
                style = BliskoText.SectionTitleSmall,
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.place_name)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    label = { Text(stringResource(R.string.place_address)) },
                    singleLine = true,
                )
                Text(
                    stringResource(R.string.place_labels),
                    Modifier.padding(top = 18.dp),
                    style = BliskoText.RowLabel,
                )
                Text(
                    stringResource(R.string.place_labels_hint),
                    Modifier.padding(top = 2.dp, bottom = 8.dp),
                    style = BliskoText.Small,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    chips.forEach { label ->
                        LabelToggleChip(label, selected = isSelected(label), onToggle = { toggle(label) })
                    }
                }
                Row(
                    Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = customLabel,
                        onValueChange = { customLabel = it.take(CUSTOM_CATEGORY_MAX_LENGTH) },
                        modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.place_label_custom)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { addCustom() }),
                    )
                    IconButton(onClick = { addCustom() }, enabled = customLabel.isNotBlank()) {
                        Icon(Icons.Outlined.Add, stringResource(R.string.cd_add_label), tint = BliskoColors.Forest)
                    }
                }
                if (onDelete != null) {
                    TextButton(onClick = onDelete, Modifier.padding(top = 8.dp)) {
                        Text(stringResource(R.string.place_delete), color = BliskoColors.Coral)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedAddress = address.trim()
                    // Zmieniony adres – współrzędne wyznaczy ponownie geokodowanie.
                    val addressChanged = trimmedAddress != initial.address.trim()
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            address = trimmedAddress,
                            labels = labels,
                            latitude = if (addressChanged) null else initial.latitude,
                            longitude = if (addressChanged) null else initial.longitude,
                        ),
                    )
                },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Chip etykiety z zaznaczeniem (wybór wielokrotny). */
@Composable
private fun LabelToggleChip(label: String, selected: Boolean, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(11.dp)
    Row(
        Modifier
            .height(31.dp)
            .clip(shape)
            .background(if (selected) BliskoColors.Forest else BliskoColors.Card)
            .border(1.dp, if (selected) BliskoColors.Forest else BliskoColors.Line, shape)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (selected) Icon(Icons.Outlined.Check, null, Modifier.size(14.dp), tint = Color.White)
        Text(
            label,
            style = BliskoText.Button.copy(fontSize = 10.sp, color = if (selected) Color.White else BliskoColors.Muted),
        )
    }
}

/** Kto może usunąć miejsce: DOM i PRACA zostają (zadania „w domu” / „w pracy” się do nich odwołują). */
val Place.deletable: Boolean get() = kind == PlaceKind.SAVED && id != 0L
