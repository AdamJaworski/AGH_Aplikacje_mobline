package com.example.apkmoblineprojekt.data

import com.example.apkmoblineprojekt.data.model.PresetPlaceLabels
import com.example.apkmoblineprojekt.data.model.placeLabelChoices
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceLabelsTest {
    @Test
    fun choicesStartWithPresets() {
        assertEquals(PresetPlaceLabels, placeLabelChoices(emptyList()))
    }

    @Test
    fun customLabelsAreAppendedSortedWithoutDuplicates() {
        // „rodzina” to już gotowa „Rodzina” – nie dublujemy jej.
        val choices = placeLabelChoices(listOf("siłownia", "rodzina", "Basen"))
        assertEquals(PresetPlaceLabels + listOf("Basen", "siłownia"), choices)
    }
}
