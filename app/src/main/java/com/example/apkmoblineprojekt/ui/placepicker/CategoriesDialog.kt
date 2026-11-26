package com.example.apkmoblineprojekt.ui.placepicker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apkmoblineprojekt.R
import com.example.apkmoblineprojekt.data.model.CUSTOM_CATEGORY_MAX_LENGTH
import com.example.apkmoblineprojekt.data.model.PlaceCategory
import com.example.apkmoblineprojekt.ui.theme.BliskoColors
import com.example.apkmoblineprojekt.ui.theme.BliskoText
import com.example.apkmoblineprojekt.ui.util.CustomCategoryIcon
import com.example.apkmoblineprojekt.ui.util.icon
import com.example.apkmoblineprojekt.ui.util.labelRes

/**
 * Pełna lista kategorii: wyszukiwarka, wbudowane kategorie, własne kategorie użytkownika
 * (z możliwością usunięcia) i dodawanie nowej kategorii z wpisanego tekstu.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoriesDialog(
    selectedCategory: PlaceCategory?,
    selectedCustom: String?,
    customCategories: List<String>,
    onDismiss: () -> Unit,
    onSelectCategory: (PlaceCategory) -> Unit,
    onSelectCustom: (String) -> Unit,
    onAddCustom: (String) -> Unit,
    onDeleteCustom: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val trimmed = query.trim()

    val builtIn = PlaceCategory.entries.map { it to stringResource(it.labelRes) }
    val matchingBuiltIn = builtIn.filter { (_, label) -> label.contains(trimmed, ignoreCase = true) }
    val matchingCustom = customCategories.filter { it.contains(trimmed, ignoreCase = true) }
    // „Dodaj” tylko, gdy nie ma już kategorii o dokładnie tej nazwie.
    val exists = builtIn.any { it.second.equals(trimmed, ignoreCase = true) } ||
        customCategories.any { it.equals(trimmed, ignoreCase = true) }
    val canAdd = trimmed.isNotEmpty() && !exists

    fun addOrSelect() {
        if (trimmed.isEmpty()) return
        val builtInMatch = builtIn.firstOrNull { it.second.equals(trimmed, ignoreCase = true) }?.first
        when {
            builtInMatch != null -> onSelectCategory(builtInMatch)
            else -> onAddCustom(trimmed) // repozytorium zwróci istniejącą, jeśli różni się tylko wielkością liter
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BliskoColors.Card,
        title = { Text(stringResource(R.string.categories_title), style = BliskoText.SectionTitleSmall) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(CUSTOM_CATEGORY_MAX_LENGTH) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.categories_search)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addOrSelect() }),
                )
                if (canAdd) {
                    TextButton(onClick = { onAddCustom(trimmed) }, Modifier.padding(top = 4.dp)) {
                        Icon(Icons.Outlined.Add, null, Modifier.size(18.dp), tint = BliskoColors.Forest)
                        Text(
                            stringResource(R.string.categories_add, trimmed),
                            Modifier.padding(start = 6.dp),
                            color = BliskoColors.Forest,
                        )
                    }
                }
                if (matchingCustom.isNotEmpty()) {
                    GroupHeading(stringResource(R.string.categories_custom))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        matchingCustom.forEach { name ->
                            CategoryChip(
                                icon = CustomCategoryIcon,
                                label = name,
                                selected = selectedCustom.equals(name, ignoreCase = true),
                                onClick = { onSelectCustom(name) },
                                onDelete = { onDeleteCustom(name) },
                                deleteDescription = stringResource(R.string.cd_delete_category, name),
                            )
                        }
                    }
                }
                if (matchingBuiltIn.isNotEmpty()) {
                    GroupHeading(stringResource(R.string.categories_builtin))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        matchingBuiltIn.forEach { (category, label) ->
                            CategoryChip(
                                icon = category.icon,
                                label = label,
                                selected = selectedCategory == category,
                                onClick = { onSelectCategory(category) },
                            )
                        }
                    }
                }
                if (matchingBuiltIn.isEmpty() && matchingCustom.isEmpty() && !canAdd) {
                    Text(
                        stringResource(R.string.categories_empty),
                        Modifier.padding(top = 12.dp),
                        style = BliskoText.Small,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}

@Composable
private fun GroupHeading(text: String) {
    Text(text, Modifier.padding(top = 16.dp, bottom = 8.dp), style = BliskoText.RowLabel)
}

@Composable
private fun CategoryChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    deleteDescription: String? = null,
) {
    val shape = RoundedCornerShape(11.dp)
    val content = if (selected) Color.White else BliskoColors.Ink
    Row(
        Modifier
            .height(33.dp)
            .clip(shape)
            .background(if (selected) BliskoColors.Coral else BliskoColors.Card)
            .border(1.dp, if (selected) BliskoColors.Coral else BliskoColors.Line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 9.dp, end = if (onDelete != null) 4.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, null, Modifier.size(15.dp), tint = if (selected) Color.White else BliskoColors.Forest)
        Text(label, style = BliskoText.Button.copy(fontSize = 10.sp, color = content), maxLines = 1)
        if (onDelete != null) {
            Icon(
                Icons.Outlined.Close,
                deleteDescription,
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onDelete)
                    .padding(4.dp),
                tint = if (selected) Color.White else BliskoColors.Muted,
            )
        }
    }
}
