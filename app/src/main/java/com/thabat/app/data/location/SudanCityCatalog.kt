package com.thabat.app.data.location

import com.thabat.app.domain.model.CityLocation
import com.thabat.app.domain.model.DefaultLocation

/**
 * Curated offline selector: 18 Sudanese states × 3 populated places.
 * Coordinates are WGS84 and all locations use Africa/Khartoum.
 */
object SudanCityCatalog {
    private const val ZONE = "Africa/Khartoum"

    val cities: List<CityLocation> = listOf(
        // ولاية الخرطوم
        CityLocation("SD01-KHARTOUM", "SD01", "ولاية الخرطوم", "الخرطوم", 15.552, 32.532, ZONE),
        CityLocation("SD01-OMDURMAN", "SD01", "ولاية الخرطوم", "أم درمان", 15.645, 32.478, ZONE),
        CityLocation("SD01-BAHRI", "SD01", "ولاية الخرطوم", "الخرطوم بحري", 15.649, 32.535, ZONE),

        // ولاية شمال دارفور
        CityLocation("SD02-FASHER", "SD02", "ولاية شمال دارفور", "الفاشر", 13.628, 25.349, ZONE),
        CityLocation("SD02-KUTUM", "SD02", "ولاية شمال دارفور", "كتم", 14.2108373, 24.649584, ZONE),
        CityLocation("SD02-MELLIT", "SD02", "ولاية شمال دارفور", "مليط", 14.1394199, 25.5504429, ZONE),

        // ولاية جنوب دارفور
        CityLocation("SD03-NYALA", "SD03", "ولاية جنوب دارفور", "نيالا", 12.049, 24.881, ZONE),
        CityLocation("SD03-TULUS", "SD03", "ولاية جنوب دارفور", "تلس", 11.0931843, 24.5306934, ZONE),
        CityLocation("SD03-BURAM", "SD03", "ولاية جنوب دارفور", "برام", 10.8616617, 25.1583291, ZONE),

        // ولاية غرب دارفور
        CityLocation("SD04-GENEINA", "SD04", "ولاية غرب دارفور", "الجنينة", 13.43389, 22.43472, ZONE),
        CityLocation("SD04-FORO_BARANGA", "SD04", "ولاية غرب دارفور", "فور برنقا", 12.12694, 22.59806, ZONE),
        CityLocation("SD04-BEIDA", "SD04", "ولاية غرب دارفور", "بيضا", 12.71391, 21.89534, ZONE),

        // ولاية شرق دارفور
        CityLocation("SD05-ED_DAEIN", "SD05", "ولاية شرق دارفور", "الضعين", 11.46083, 26.12833, ZONE),
        CityLocation("SD05-ABU_KARINKA", "SD05", "ولاية شرق دارفور", "أبو كارنكا", 11.58719, 26.5453, ZONE),
        CityLocation("SD05-ADILA", "SD05", "ولاية شرق دارفور", "عديلة", 11.33356, 27.00198, ZONE),

        // ولاية وسط دارفور
        CityLocation("SD06-ZALINGEI", "SD06", "ولاية وسط دارفور", "زالنجي", 12.91341, 23.47381, ZONE),
        CityLocation("SD06-MUKJAR", "SD06", "ولاية وسط دارفور", "مكجر", 11.99293, 23.3271, ZONE),
        CityLocation("SD06-NERTITI", "SD06", "ولاية وسط دارفور", "نيرتي", 12.9668, 24.03358, ZONE),

        // ولاية جنوب كردفان
        CityLocation("SD07-KADUGLI", "SD07", "ولاية جنوب كردفان", "كادوقلي", 11.0086, 29.7156, ZONE),
        CityLocation("SD07-DILLING", "SD07", "ولاية جنوب كردفان", "الدلنج", 12.0402, 29.6537, ZONE),
        CityLocation("SD07-ABU_JUBEIHA", "SD07", "ولاية جنوب كردفان", "أبو جبيهة", 11.3279772, 31.6145455, ZONE),

        // ولاية النيل الأزرق
        CityLocation("SD08-DAMAZIN", "SD08", "ولاية النيل الأزرق", "الدمازين", 11.7891, 34.3592, ZONE),
        CityLocation("SD08-ROSEIRES", "SD08", "ولاية النيل الأزرق", "الروصيرص", 11.8633, 34.3877, ZONE),
        CityLocation("SD08-KURMUK", "SD08", "ولاية النيل الأزرق", "الكرمك", 10.55662, 34.28495, ZONE),

        // ولاية النيل الأبيض
        CityLocation("SD09-KOSTI", "SD09", "ولاية النيل الأبيض", "كوستي", 13.1521864, 32.6725113, ZONE),
        CityLocation("SD09-RABAK", "SD09", "ولاية النيل الأبيض", "ربك", 13.1845, 32.7398, ZONE),
        CityLocation("SD09-DUEIM", "SD09", "ولاية النيل الأبيض", "الدويم", 13.997187, 32.30946, ZONE),

        // ولاية البحر الأحمر
        CityLocation("SD10-PORT_SUDAN", "SD10", "ولاية البحر الأحمر", "بورتسودان", 19.617, 37.216, ZONE),
        CityLocation("SD10-TOKAR", "SD10", "ولاية البحر الأحمر", "طوكر", 18.4303582, 37.7339322, ZONE),
        CityLocation("SD10-HAYA", "SD10", "ولاية البحر الأحمر", "هيا", 18.3329475, 36.3860147, ZONE),

        // ولاية كسلا
        CityLocation("SD11-KASSALA", "SD11", "ولاية كسلا", "كسلا", 15.451, 36.400, ZONE),
        CityLocation("SD11-NEW_HALFA", "SD11", "ولاية كسلا", "حلفا الجديدة", 15.3202, 35.6038, ZONE),
        CityLocation("SD11-AROMA", "SD11", "ولاية كسلا", "أروما", 15.81, 36.13657, ZONE),

        // ولاية القضارف
        CityLocation("SD12-GEDAREF", "SD12", "ولاية القضارف", "القضارف", 14.035, 35.383, ZONE),
        CityLocation("SD12-FAO", "SD12", "ولاية القضارف", "الفاو", 14.10755, 34.09181, ZONE),
        CityLocation("SD12-HAWATA", "SD12", "ولاية القضارف", "الحواتة", 13.41763, 34.63368, ZONE),

        // ولاية شمال كردفان
        CityLocation("SD13-OBEID", "SD13", "ولاية شمال كردفان", "الأبيض", 13.184, 30.217, ZONE),
        CityLocation("SD13-BARA", "SD13", "ولاية شمال كردفان", "بارا", 13.6968325, 30.3703697, ZONE),
        CityLocation("SD13-UMM_RUWABA", "SD13", "ولاية شمال كردفان", "أم روابة", 12.905825, 31.2147916, ZONE),

        // ولاية سنار
        CityLocation("SD14-SENNAR", "SD14", "ولاية سنار", "سنار", 13.5424, 33.6104, ZONE),
        CityLocation("SD14-SINGA", "SD14", "ولاية سنار", "سنجة", 13.1441, 33.9284, ZONE),
        CityLocation("SD14-DINDER", "SD14", "ولاية سنار", "الدندر", 13.26589, 34.14139, ZONE),

        // ولاية الجزيرة
        DefaultLocation.alHasahisa,
        CityLocation("SD15-WAD_MADANI", "SD15", "ولاية الجزيرة", "ود مدني", 14.401, 33.520, ZONE),
        CityLocation("SD15-RUFAA", "SD15", "ولاية الجزيرة", "رفاعة", 14.7677692, 33.3659991, ZONE),

        // ولاية نهر النيل
        CityLocation("SD16-ATBARA", "SD16", "ولاية نهر النيل", "عطبرة", 17.690719, 33.98073, ZONE),
        CityLocation("SD16-SHENDI", "SD16", "ولاية نهر النيل", "شندي", 16.6884963, 33.432286, ZONE),
        CityLocation("SD16-BERBER", "SD16", "ولاية نهر النيل", "بربر", 18.0263236, 33.9925728, ZONE),

        // الولاية الشمالية
        CityLocation("SD17-DONGOLA", "SD17", "الولاية الشمالية", "دنقلا", 19.1729, 30.4732, ZONE),
        CityLocation("SD17-WADI_HALFA", "SD17", "الولاية الشمالية", "وادي حلفا", 21.79577, 31.37129, ZONE),
        CityLocation("SD17-MEROWE", "SD17", "الولاية الشمالية", "مروي", 18.4811972, 31.8171688, ZONE),

        // ولاية غرب كردفان
        CityLocation("SD18-AL_FULA", "SD18", "ولاية غرب كردفان", "الفولة", 11.71087, 28.34293, ZONE),
        CityLocation("SD18-EN_NAHUD", "SD18", "ولاية غرب كردفان", "النهود", 12.692159, 28.422103, ZONE),
        CityLocation("SD18-BABANUSA", "SD18", "ولاية غرب كردفان", "بابنوسة", 11.2829202, 27.331109, ZONE)
    )

    val states: List<Pair<String, String>> = listOf(
        "SD01" to "ولاية الخرطوم",
        "SD02" to "ولاية شمال دارفور",
        "SD03" to "ولاية جنوب دارفور",
        "SD04" to "ولاية غرب دارفور",
        "SD05" to "ولاية شرق دارفور",
        "SD06" to "ولاية وسط دارفور",
        "SD07" to "ولاية جنوب كردفان",
        "SD08" to "ولاية النيل الأزرق",
        "SD09" to "ولاية النيل الأبيض",
        "SD10" to "ولاية البحر الأحمر",
        "SD11" to "ولاية كسلا",
        "SD12" to "ولاية القضارف",
        "SD13" to "ولاية شمال كردفان",
        "SD14" to "ولاية سنار",
        "SD15" to "ولاية الجزيرة",
        "SD16" to "ولاية نهر النيل",
        "SD17" to "الولاية الشمالية",
        "SD18" to "ولاية غرب كردفان"
    )

    fun citiesForState(stateId: String): List<CityLocation> =
        cities.filter { it.stateId == stateId }

    init {
        require(states.size == 18) { "Sudan catalog must contain exactly 18 states." }
        require(cities.size == 54) { "Sudan catalog must contain exactly 54 selected cities." }
        require(cities.map { it.id }.distinct().size == 54) { "City IDs must be unique." }
        require(states.all { (_, name) -> cities.any { it.stateName == name } }) {
            "Every state must have three city entries."
        }
        require(states.all { (id, _) -> citiesForState(id).size == 3 }) {
            "Each Sudanese state must have exactly three cities."
        }
    }
}
