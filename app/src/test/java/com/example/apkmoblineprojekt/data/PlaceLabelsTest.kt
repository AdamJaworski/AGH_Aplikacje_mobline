package com.example.apkmoblineprojekt.data

import com.example.apkmoblineprojekt.data.model.placeLabelChoices
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceLabelsTest {
    private val builtIn = listOf("Apteka", "Sklep spożywczy")

    @Test
    fun builtInCategoriesComeFirst() {
        assertEquals(builtIn, placeLabelChoices(builtIn, emptyList(), emptyList()))
    }

    @Test
    fun customAndUsedLabelsAreAppendedSortedWithoutDuplicates() {
        // „apteka” to już wbudowana „Apteka”, a „Basen” jest i własną kategorią, i użytą etykietą.
        val choices = placeLabelChoices(builtIn, custom = listOf("Sklep rowerowy", "Basen"), used = listOf("apteka", "Basen"))
        assertEquals(builtIn + listOf("Basen", "Sklep rowerowy"), choices)
    }
}
