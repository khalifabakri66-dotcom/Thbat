package com.thabat.app.domain.model

enum class IslamicEventType(val arabicName: String) {
    HIJRI_NEW_YEAR("رأس السنة الهجرية"),
    ASHURA("عاشوراء"),
    MAWLID("المولد النبوي"),
    ISRA_MIRAJ("الإسراء والمعراج"),
    RAMADAN_START("دخول رمضان"),
    EID_AL_FITR("عيد الفطر"),
    ARAFAH("يوم عرفة"),
    EID_AL_ADHA("عيد الأضحى")
}

data class IslamicEventDate(
    val type: IslamicEventType,
    val hijriYear: Int,
    val hijriMonth: Int,
    val hijriDay: Int,
    val estimatedGregorianDate: java.time.LocalDate,
    val dateIsConfirmed: Boolean
)
