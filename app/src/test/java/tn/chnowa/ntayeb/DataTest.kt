package tn.chnowa.ntayeb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataTest {
    @Test fun everyRecipeIsConsistent() {
        val known = categories.flatMap { it.ingredients }.toSet()
        assertEquals(31, recipes.size)
        assertEquals(recipes.size, recipes.map { it.name }.toSet().size)
        recipes.forEach {
            assertEquals(it.name, it.needs.size, it.quantities.size)
            assertTrue(it.name, known.containsAll(it.needs))
            assertTrue(it.name, it.cuisine in cuisineFlags)
        }
    }

    @Test fun completeRecipeComesFirst() {
        val salad = recipes.first { it.name == "سلطة تونسية" }
        val first = findMatches(salad.needs.toSet(), recipes).first()
        assertEquals(salad, first.recipe)
        assertTrue(first.missing.isEmpty())
    }

    @Test fun nothingSelectedGivesNothing() {
        assertTrue(findMatches(emptySet(), recipes).isEmpty())
    }
}
