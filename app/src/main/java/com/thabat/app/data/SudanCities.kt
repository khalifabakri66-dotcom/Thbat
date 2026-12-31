package com.thabat.app.data

data class City(val name: String, val latitude: Double, val longitude: Double)
data class StateCities(val state: String, val cities: List<City>)

/** Coordinates are approximate city-centre coordinates; verify against an authoritative gazetteer before release. */
val sudanStates = listOf(
    StateCities("الخرطوم", listOf(City("الخرطوم",15.5007,32.5599),City("أم درمان",15.6445,32.4777),City("بحري",15.6394,32.5349))),
    StateCities("الجزيرة", listOf(City("الحصاحيصا",14.7526,33.2984),City("ود مدني",14.4012,33.5199),City("المناقل",14.2459,32.9891))),
    StateCities("القضارف", listOf(City("القضارف",14.0349,35.3834),City("الفاو",13.5333,34.6333),City("دوكة",13.9167,35.3167))),
    StateCities("كسلا", listOf(City("كسلا",15.4500,36.4000),City("حلفا الجديدة",15.3167,35.6000),City("أروما",15.8167,36.1333))),
    StateCities("البحر الأحمر", listOf(City("بورتسودان",19.6158,37.2164),City("سواكن",19.1059,37.3321),City("طوكر",18.4254,37.7290))),
    StateCities("نهر النيل", listOf(City("الدامر",17.5928,33.9592),City("عطبرة",17.7022,33.9864),City("شندي",16.6915,33.4341))),
    StateCities("الشمالية", listOf(City("دنقلا",19.1816,30.4769),City("مروي",18.4785,31.8168),City("كريمة",18.5500,31.8500))),
    StateCities("النيل الأبيض", listOf(City("ربك",13.1809,32.7390),City("كوستي",13.1629,32.6635),City("الدويم",14.0012,32.3116))),
    StateCities("النيل الأزرق", listOf(City("الدمازين",11.7891,34.3592),City("الروصيرص",11.8659,34.3869),City("باو",11.3000,34.1000))),
    StateCities("سنار", listOf(City("سنجة",13.1483,33.9312),City("سنار",13.5500,33.6000),City("الدندر",13.2000,34.1667))),
    StateCities("شمال كردفان", listOf(City("الأبيض",13.1842,30.2167),City("الرهد",12.7167,30.6500),City("أم روابة",12.9061,31.2158))),
    StateCities("جنوب كردفان", listOf(City("كادوقلي",11.0167,29.7167),City("الدلنج",12.0500,29.6500),City("أبو جبيهة",11.4565,31.2285))),
    StateCities("غرب كردفان", listOf(City("الفولة",11.7329,28.3579),City("بابنوسة",11.3333,27.8000),City("المجلد",11.0333,27.7333))),
    StateCities("شمال دارفور", listOf(City("الفاشر",13.6279,25.3494),City("كبكابية",13.6000,24.0833),City("مليط",14.1833,25.0833))),
    StateCities("جنوب دارفور", listOf(City("نيالا",12.0535,24.8910),City("الضعين",11.4619,26.1258),City("برام",11.0000,25.0000))),
    StateCities("شرق دارفور", listOf(City("الضعين",11.4619,26.1258),City("عديلة",11.2000,26.5000),City("أبو كارنكا",11.1333,26.1333))),
    StateCities("وسط دارفور", listOf(City("زالنجي",12.9092,23.4706),City("وادي صالح",12.7000,23.3000),City("أم دخن",12.5000,22.8000))),
    StateCities("غرب دارفور", listOf(City("الجنينة",13.4500,22.4500),City("هبيلا",13.4500,22.0000),City("كرينك",13.5000,22.6500)))
)

val defaultCity = sudanStates.first { it.state == "الجزيرة" }.cities.first { it.name == "الحصاحيصا" }
