package com.thabat.app.data.location

object CityCatalogValidator {
    fun validate(): List<String> {
        val errors = mutableListOf<String>()
        if (SudanCityCatalog.states.size != 18) errors += "Expected 18 states"
        if (SudanCityCatalog.cities.size != 54) errors += "Expected 54 cities"
        if (SudanCityCatalog.cities.map { it.id }.distinct().size != 54) errors += "Duplicate city IDs"
        SudanCityCatalog.states.forEach { (id, name) ->
            val rows = SudanCityCatalog.cities.filter { it.stateId == id }
            if (rows.size != 3 || rows.any { it.stateName != name }) errors += "Invalid city entries for $name"
        }
        if (SudanCityCatalog.cities.none { it.id == "SD15-HASAHISA" }) errors += "Default city missing"
        return errors
    }
}
