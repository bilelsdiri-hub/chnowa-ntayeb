package tn.chnowa.ntayeb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataTest {
    @Test fun everyRecipeIsConsistent() {
        val known = categories.flatMap { it.ingredients }.toSet()
        assertEquals(10, recipes.size)
        recipes.forEach {
            assertEquals(it.name, it.needs.size, it.quantities.size)
            assertTrue(it.name, known.containsAll(it.needs))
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
