package com.quran.app2

/** المصدر الصوتي الأساسي: AlQuran Cloud، قائمة ملفات السور الكاملة. */
internal object QuranAudioPrimarySource {
    private const val EDITIONS_API = "https://api.alquran.cloud/v1/edition/format/audio"
    private const val SURAH_INVENTORY = "https://cdn.islamic.network/quran/info/by-surah/info.txt"
    private const val SURAH_CDN = "https://cdn.islamic.network/quran/audio-surah"

    /**
     * القائمة المعتمدة هي تقاطع:
     * 1) أسماء/معرّفات القراء الرسمية من AlQuran Cloud.
     * 2) المعرّفات الموجودة في فهرس CDN المخصص لملفات السور الكاملة.
     *
     * لا نستخدم /edition/format/audio وحده لأنه يشمل تسجيلات آية بآية أيضاً.
     */
    fun getReciters(): List<QuranAudioRepository.Reciter> {
        val bitrateByEdition = getFullSurahEditions()
        check(bitrateByEdition.isNotEmpty()) {
            "فهرس AlQuran Cloud لم يرجع أي إصدار صوتي للسور الكاملة"
        }

        val root = QuranAudioHttp.getJson(EDITIONS_API)
        check(root.optString("code") == "200") { "تعذّر تحميل بيانات أسماء قراء AlQuran Cloud" }
        val editions = root.getJSONArray("data")
        val metadataByIdentifier = buildMap {
            for (index in 0 until editions.length()) {
                val item = editions.getJSONObject(index)
                val identifier = item.optString("identifier").trim()
                if (identifier.isNotEmpty()) put(identifier, item)
            }
        }

        // فهرس by-surah هو المرجع الذي يحدد القراء أصحاب تسجيلات السور الكاملة.
        // لا نستبعد معرّفاً لمجرد أن واجهة editions العامة لا تعرض بيانات اسمه.
        return bitrateByEdition.map { (identifier, bitrate) ->
            val metadata = metadataByIdentifier[identifier]
            val arabicName = metadata?.optString("name").orEmpty().trim()
            val englishName = metadata?.optString("englishName").orEmpty().trim()
            QuranAudioRepository.Reciter(
                id = identifier,
                name = arabicName.ifBlank { englishName.ifBlank { identifier } },
                editionIdentifier = identifier,
                englishName = englishName,
                audioBitrate = bitrate
            )
        }
    }

    /**
     * فهرس by-surah/info.txt يعرض المجلدات المتاحة حسب جودة الصوت.
     * كل معرّف في هذا الفهرس هو إصدار مخصص لملفات السور، وليس ayah CDN.
     * نفضّل 128 kbps، ثم نستخدم أعلى جودة أخرى يعلنها الفهرس.
     */
    private fun getFullSurahEditions(): Map<String, Int> {
        val inventory = QuranAudioHttp.getText(SURAH_INVENTORY)
        val result = linkedMapOf<String, Int>()
        var currentBitrate = 0

        for (line in inventory.lineSequence()) {
            val bitrateMatch = Regex("""(?:├──|└──)\s*(\d{2,3})\s*$""").find(line)
            if (bitrateMatch != null) {
                currentBitrate = bitrateMatch.groupValues[1].toIntOrNull() ?: 0
                continue
            }

            val editionMatch = Regex("""([a-z]{2}\.[a-z0-9]+)\s*$""", RegexOption.IGNORE_CASE)
                .find(line.trim())
            if (editionMatch != null && currentBitrate > 0) {
                val identifier = editionMatch.groupValues[1]
                val previous = result[identifier] ?: 0
                if (currentBitrate > previous) result[identifier] = currentBitrate
            }
        }
        return result
    }

    /** رابط MP3 واحد للسورة كاملة. */
    fun getSurahAudio(
        surahNumber: Int,
        reciter: QuranAudioRepository.Reciter
    ): QuranAudioRepository.SurahAudio {
        require(surahNumber in 1..114) { "رقم السورة يجب أن يكون بين 1 و114" }
        val edition = reciter.editionIdentifier
        check(edition.isNotBlank()) { "معرّف إصدار القارئ غير متاح" }
        val bitrate = reciter.audioBitrate
        check(bitrate > 0) { "جودة ملف السورة غير محددة لهذا القارئ" }

        val url = "$SURAH_CDN/$bitrate/$edition/$surahNumber.mp3"
        check(QuranAudioHttp.isReachable(url)) {
            "ملف السورة رقم $surahNumber غير متاح لهذا القارئ على AlQuran Cloud"
        }
        return QuranAudioRepository.SurahAudio(
            surahNumber = surahNumber,
            reciter = reciter,
            provider = QuranAudioRepository.Provider.ALQURAN_CLOUD,
            url = url
        )
    }
}
