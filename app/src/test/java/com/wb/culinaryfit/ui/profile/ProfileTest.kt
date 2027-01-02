package com.wb.culinaryfit.ui.profile

import com.wb.culinaryfit.data.api.Profile
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileTest {

    /** The server's shape: no goal (it belongs to a plan), and targets the app doesn't read. */
    private fun profile(sex: String) = Json { ignoreUnknownKeys = true }.decodeFromString<Profile>(
        """{"sex":"$sex","age":30,"heightCm":180.0,"weightKg":80.0,"activity":"sedentary","diets":[],
            "earnBackFactor":0.5,"targetsByGoal":{"lose":{"kcal":1636}}}""",
    )

    @Test
    fun `everyday burn is resting burn times 1_2`() {
        assertEquals(2136, everydayBurn(profile("male")))   // (800 + 1125 - 150 + 5) * 1.2
        assertEquals(1937, everydayBurn(profile("female"))) // (800 + 1125 - 150 - 161) * 1.2
    }
}
