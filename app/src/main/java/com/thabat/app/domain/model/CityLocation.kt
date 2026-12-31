package com.thabat.app.domain.model

data class CityLocation(
    val id: String,
    val stateId: String,
    val stateName: String,
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
) {
    init {
        require(latitude in -90.0..90.0)
        require(longitude in -180.0..180.0)
    }
}

object DefaultLocation {
    val alHasahisa = CityLocation(
        id = "SD15-HASAHISA",
        stateId = "SD15",
        stateName = "ولاية الجزيرة",
        cityName = "الحصاحيصا",
        latitude = 14.73972,
        longitude = 33.29417,
        timeZoneId = "Africa/Khartoum"
    )
}
