package com.monetra.app

import com.monetra.app.data.entity.BudgetEntity
import com.monetra.app.data.remote.DefaultCategories
import org.junit.Assert.*
import org.junit.Test

class DataModelTest {
    @Test fun budgetIdIsDeterministicSoThereAreNoDuplicates() {
        assertEquals("202612_all", BudgetEntity.idFor(202612, null))
        assertEquals("202612_makan", BudgetEntity.idFor(202612, "makan"))
        assertEquals(BudgetEntity.idFor(202612, "makan"), BudgetEntity.idFor(202612, "makan"))
    }

    @Test fun defaultCategoryIdsAreUniqueSlugs() {
        val ids = DefaultCategories.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it.matches(Regex("[a-z]+")) })
    }

    @Test fun billCategoryNamesResolveToCategoryIds() {
        assertEquals("utilitas", DefaultCategories.idForName("Utilitas"))
        assertEquals("lainnya", DefaultCategories.idForName("Asuransi"))   // unknown name falls back to "Lainnya"
        assertEquals("lainnya", DefaultCategories.idForName("Cicilan"))
    }

    @Test fun incomeAndExpenseCategoriesBothExist() {
        assertTrue(DefaultCategories.all.any { it.type == "INCOME" })
        assertTrue(DefaultCategories.all.any { it.type == "EXPENSE" })
    }
}
