package com.wb.culinaryfit.data.api

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The app's models must read the server's JSON as Jackson writes it, nulls and extra fields included. */
class ApiModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun readsAMealPlanAsTheServerSendsIt() {
        val plan = json.decodeFromString(MealPlanDetail.serializer(), """
            {"id":"p1","name":"Week of Dec 15","startDate":"2026-12-15","endDate":"2026-12-21","entries":[
              {"id":"e1","plannedDate":"2026-12-21","mealType":"dinner","servings":2,"notes":null,
               "recipeId":"r1","recipeTitle":"Dal","available":true,
               "nutrition":{"perServing":{"kcal":450,"proteinG":20.5,"carbsG":60.0,"fatG":12.0,"satFatG":2.0,
                 "fibreG":9.0,"sugarsG":4.0,"sodiumMg":300},"complete":true}},
              {"id":"e2","plannedDate":"2026-12-21","mealType":"lunch","servings":1,"notes":null,
               "recipeId":null,"recipeTitle":null,"available":false,"nutrition":{"perServing":null,"complete":false}}
            ]}
        """)
        assertEquals(2, plan.entries.size)
        assertEquals(450.0, plan.entries[0].nutrition!!.perServing!!.kcal, 0.0)
        assertNull(plan.entries[1].nutrition!!.perServing)
    }

    @Test
    fun readsPlanSummaries() {
        val plans = json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(MealPlanSummary.serializer()),
            """[{"id":"p1","name":"Week","startDate":"2026-12-15","endDate":"2026-12-21","entryCount":14}]""")
        assertEquals("2026-12-15", plans[0].startDate)
    }
}
