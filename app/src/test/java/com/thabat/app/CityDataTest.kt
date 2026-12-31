package com.thabat.app

import com.thabat.app.data.defaultCity
import com.thabat.app.data.sudanStates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CityDataTest {
    @Test fun hasEighteenStatesAndThreeCitiesEach() { assertEquals(18, sudanStates.size); assertTrue(sudanStates.all { it.cities.size == 3 }) }
    @Test fun defaultCityIsHasaheisa() { assertEquals("الحصاحيصا", defaultCity.name) }
}
