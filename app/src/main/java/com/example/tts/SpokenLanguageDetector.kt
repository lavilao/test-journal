package com.example.tts

/**
 * Picks the language of a note before it is turned into audio.
 *
 * KittenTTS has one model per language, so the voice can only be right if the
 * text is classified first. This detector is pure Kotlin (no model download,
 * no network): it looks at the script, then at high-signal characters and
 * stopwords for the eight languages the app ships voices for. It is
 * deliberately biased to Spanish — the app's own language — when the text is
 * too short or genuinely ambiguous.
 */
object SpokenLanguageDetector {

    /** Languages with a KittenTTS model, in the catalogue's order. */
    val SUPPORTED = listOf("es", "en", "de", "fr", "it", "pt", "ru", "hi")

    private val WORDS: Map<String, Set<String>> = mapOf(
        "es" to setOf(
            "el", "la", "los", "las", "que", "de", "en", "un", "una", "es", "y",
            "con", "para", "por", "mi", "mis", "su", "al", "lo", "se", "del",
            "como", "pero", "mas", "muy", "tambien", "cuando", "porque", "esto",
            "esta", "hoy", "manana", "tengo", "quiero", "nota", "notas", "dia"
        ),
        "en" to setOf(
            "the", "and", "is", "are", "was", "were", "have", "with", "this",
            "that", "for", "you", "your", "my", "me", "of", "to", "in", "it",
            "on", "be", "not", "but", "from", "they", "we", "what", "when",
            "today", "tomorrow", "need", "want", "note", "notes", "day"
        ),
        "de" to setOf(
            "der", "die", "das", "und", "ist", "nicht", "ich", "du", "mit",
            "fur", "auf", "ein", "eine", "zu", "von", "sich", "den", "dem",
            "des", "auch", "aber", "wie", "wenn", "heute", "morgen", "habe",
            "wir", "sie", "sind", "noch"
        ),
        "fr" to setOf(
            "le", "la", "les", "et", "est", "un", "une", "des", "du", "je",
            "tu", "il", "elle", "nous", "vous", "avec", "pour", "pas", "que",
            "qui", "dans", "sur", "mais", "comme", "aujourd", "hui", "demain",
            "mon", "mes", "sont", "plus"
        ),
        "it" to setOf(
            "il", "lo", "la", "gli", "le", "e", "un", "una", "di", "che",
            "non", "per", "con", "sono", "questo", "questa", "ma", "come",
            "piu", "anche", "oggi", "domani", "mio", "mia", "nota", "notte",
            "giorno", "ho", "devo"
        ),
        "pt" to setOf(
            "o", "a", "os", "as", "e", "um", "uma", "de", "que", "nao",
            "para", "com", "isso", "isto", "mas", "como", "mais", "tambem",
            "hoje", "amanha", "voce", "eu", "meu", "minha", "dia", "nota",
            "preciso", "quero"
        ),
        "ru" to setOf(
            "и", "в", "не", "на", "что", "это", "я", "ты", "он", "она",
            "мы", "вы", "они", "как", "но", "для", "с", "по", "из", "у",
            "же", "так", "сегодня", "завтра", "заметка"
        ),
        "hi" to setOf(
            "और", "है", "में", "की", "का", "को", "से", "पर", "यह", "वह",
            "नहीं", "कि", "के", "एक", "था", "हैं", "आज", "कल", "मुझे"
        )
    )

    /** Characters that almost only belong to one of the supported languages. */
    private val CHARACTER_HINTS: List<Triple<Char, String, Int>> = listOf(
        Triple('ñ', "es", 4),
        Triple('¿', "es", 4),
        Triple('¡', "es", 4),
        Triple('ã', "pt", 4),
        Triple('õ', "pt", 4),
        Triple('ß', "de", 4),
        Triple('ä', "de", 2),
        Triple('ö', "de", 2),
        Triple('ü', "de", 2),
        Triple('ç', "fr", 2),
        Triple('œ', "fr", 4),
        Triple('ì', "it", 3),
        Triple('ò', "it", 3),
        Triple('ù', "it", 3)
    )

    /**
     * Returns one of [SUPPORTED]. Blank or too-short text falls back to
     * [fallback] because guessing a voice from two words is worse than using
     * the app's own language.
     */
    fun detect(text: String, fallback: String = "es"): String {
        val clean = text.trim()
        if (clean.length < 6) return fallback

        val lower = clean.lowercase()
        val letters = lower.count { it.isLetter() }.coerceAtLeast(1)

        // Script first: Cyrillic and Devanagari are unambiguous.
        val cyrillic = lower.count { it in '\u0400'..'\u04FF' }
        val devanagari = lower.count { it in '\u0900'..'\u097F' }
        if (cyrillic.toFloat() / letters >= 0.45f) return "ru"
        if (devanagari.toFloat() / letters >= 0.45f) return "hi"

        val scores = HashMap<String, Int>(SUPPORTED.size)
        SUPPORTED.forEach { scores[it] = 0 }

        CHARACTER_HINTS.forEach { (char, language, weight) ->
            val hits = lower.count { it == char }
            if (hits > 0) scores[language] = (scores[language] ?: 0) + weight * hits.coerceAtMost(3)
        }

        val tokens = lower.split(Regex("[^\\p{L}]+")).filter { it.isNotBlank() }
        tokens.forEach { token ->
            WORDS.forEach { (language, words) ->
                if (token in words) scores[language] = (scores[language] ?: 0) + 1
            }
        }

        val ranked = scores.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
        val best = ranked.firstOrNull() ?: return fallback
        val runnerUp = ranked.getOrNull(1)?.value ?: 0

        // Too little evidence, or a tie: keep the app's language.
        if (best.value < 2) return fallback
        if (best.value - runnerUp < 1) return fallback
        return best.key
    }
}
