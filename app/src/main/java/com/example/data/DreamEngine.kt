package com.example.data

import android.content.Context
import com.example.R
import org.json.JSONArray
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 100% Offline bilingual (Hindi + English + Hinglish) AI Dream Analysis Engine.
 * Loads 115+ dream symbols from res/raw/dream_symbols.json, runs multi-keyword matching
 * and mood-aware sentiment scoring, and produces a structured 3-part reflection with
 * an intelligent fallback generator for completely unique dreams.
 */
class DreamEngine(private val context: Context) {

    val symbols: List<DreamSymbol> by lazy { loadSymbols() }

    private val symbolsById: Map<String, DreamSymbol> by lazy {
        symbols.associateBy { it.id }
    }

    private fun loadSymbols(): List<DreamSymbol> {
        val rawText = context.resources.openRawResource(R.raw.dream_symbols)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val jsonArray = JSONArray(rawText)
        val result = ArrayList<DreamSymbol>(jsonArray.length())
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            val kwArray = obj.getJSONArray("keywords")
            val keywords = ArrayList<String>(kwArray.length())
            for (j in 0 until kwArray.length()) {
                keywords.add(kwArray.getString(j).lowercase(Locale.ROOT))
            }
            result.add(
                DreamSymbol(
                    id = obj.getString("id"),
                    nameEn = obj.getString("nameEn"),
                    nameHi = obj.getString("nameHi"),
                    category = obj.getString("category"),
                    emoji = obj.getString("emoji"),
                    sentiment = obj.getString("sentiment"),
                    keywords = keywords,
                    traditionalEn = obj.getString("traditionalEn"),
                    traditionalHi = obj.getString("traditionalHi"),
                    psychologicalEn = obj.getString("psychologicalEn"),
                    psychologicalHi = obj.getString("psychologicalHi"),
                    guidanceEn = obj.getString("guidanceEn"),
                    guidanceHi = obj.getString("guidanceHi")
                )
            )
        }
        return result
    }

    fun getSymbolsByIds(ids: List<String>): List<DreamSymbol> =
        ids.mapNotNull { symbolsById[it] }

    fun getCategories(): List<String> =
        listOf("All") + symbols.map { it.category }.distinct().sorted()

    fun matchSymbols(rawDreamText: String): List<DreamSymbol> {
        val cleaned = rawDreamText.trim()
        val lower = cleaned.lowercase(Locale.ROOT)
        val tokens = lower.split(Regex("[\\s,.;:!?()\"'“”‘’/\\-]+"))
            .filter { it.isNotBlank() }
            .toSet()

        // Weighted keyword match across English, Devanagari Hindi, and Hinglish spellings
        return symbols.mapNotNull { symbol ->
            var score = 0
            for (kw in symbol.keywords) {
                val hasDevanagari = kw.any { it in '\u0900'..'\u097F' }
                val matched = when {
                    kw.contains(" ") -> lower.contains(kw)
                    hasDevanagari -> lower.contains(kw)
                    kw.length <= 3 -> tokens.contains(kw)
                    else -> tokens.contains(kw) ||
                        tokens.any { it.startsWith(kw) && abs(it.length - kw.length) <= 3 }
                }
                if (matched) {
                    score += if (kw.contains(" ") || kw.length >= 5) 3 else 2
                }
            }
            if (score > 0) symbol to score else null
        }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(4)
    }

    fun analyze(rawDreamText: String, mood: DreamMood): DreamAnalysisResult {
        val cleaned = rawDreamText.trim()
        val lower = cleaned.lowercase(Locale.ROOT)
        val scored = matchSymbols(cleaned)

        // Sentiment calculation blending symbol polarity + selected mood + cue words
        var sentiment = 0.0
        for (sym in scored) {
            sentiment += when (sym.sentiment) {
                "positive" -> 0.32
                "caution" -> -0.22
                else -> 0.05
            }
        }
        val positiveWords = listOf(
            "bright", "happy", "peace", "gold", "smile", "love", "light", "blessing",
            "शुभ", "खुश", "शांति", "रोशनी", "प्रेम", "उजाला", "जीत", "हँसी"
        )
        val cautionWords = listOf(
            "dark", "fear", "scared", "danger", "cry", "lost", "chase", "fall", "angry",
            "डर", "भय", "अंधेरा", "खतरा", "चोट", "झगड़ा", "भागना", "खो"
        )
        if (positiveWords.any { lower.contains(it) }) sentiment += 0.25
        if (cautionWords.any { lower.contains(it) }) sentiment -= 0.25
        sentiment += mood.sentimentOffset

        val scorePercent = ((sentiment + 1.1) / 2.2 * 100.0).roundToInt().coerceIn(22, 96)
        val (sentimentEn, sentimentHi) = when {
            scorePercent >= 74 -> "Auspicious Flow" to "शुभ ऊर्जा"
            scorePercent >= 56 -> "Balanced Reflection" to "संतुलित संकेत"
            scorePercent >= 40 -> "Mindful Transition" to "सजग परिवर्तन"
            else -> "Protective Awareness" to "सावधानी व सुरक्षा"
        }

        val traditionalHi: String
        val traditionalEn: String
        val psychologicalHi: String
        val psychologicalEn: String
        val guidanceHi: String
        val guidanceEn: String

        if (scored.isNotEmpty()) {
            val primary = scored.first()
            val secondary = scored.getOrNull(1)

            traditionalHi = buildString {
                append(primary.traditionalHi)
                if (secondary != null) {
                    append(" साथ ही ${secondary.nameHi} (${secondary.emoji}) की उपस्थिति जोड़ती है: ")
                    append(secondary.traditionalHi)
                }
            }
            traditionalEn = buildString {
                append(primary.traditionalEn)
                if (secondary != null) {
                    append(" Paired with ${secondary.nameEn} (${secondary.emoji}): ")
                    append(secondary.traditionalEn)
                }
            }

            psychologicalHi = buildString {
                append(primary.psychologicalHi)
                append(" ")
                append(moodPsyReflectionHi(mood))
            }
            psychologicalEn = buildString {
                append(primary.psychologicalEn)
                append(" ")
                append(moodPsyReflectionEn(mood))
            }

            guidanceHi = primary.guidanceHi
            guidanceEn = primary.guidanceEn
        } else {
            // Intelligent mood-aware fallback generator for unique / poetic dreams
            val fallback = generateFallback(cleaned, mood)
            traditionalHi = fallback.traditionalHi
            traditionalEn = fallback.traditionalEn
            psychologicalHi = fallback.psychologicalHi
            psychologicalEn = fallback.psychologicalEn
            guidanceHi = fallback.guidanceHi
            guidanceEn = fallback.guidanceEn
        }

        val bonusHi = generateBonusReflectionHi(mood, scored)
        val bonusEn = generateBonusReflectionEn(mood, scored)

        return DreamAnalysisResult(
            dreamText = cleaned,
            mood = mood,
            matchedSymbols = scored,
            traditionalHi = traditionalHi,
            traditionalEn = traditionalEn,
            psychologicalHi = psychologicalHi,
            psychologicalEn = psychologicalEn,
            guidanceHi = guidanceHi,
            guidanceEn = guidanceEn,
            bonusReflectionHi = bonusHi,
            bonusReflectionEn = bonusEn,
            sentimentLabelEn = sentimentEn,
            sentimentLabelHi = sentimentHi,
            sentimentScore = scorePercent
        )
    }

    private fun moodPsyReflectionHi(mood: DreamMood): String = when (mood) {
        DreamMood.SCARED -> "चूँकि इस सपने में डर का अनुभव हुआ, आपका मन वर्तमान में किसी अनिश्चितता से सुरक्षा चाहता है।"
        DreamMood.HAPPY -> "सपने में मिली प्रसन्नता संकेत देती है कि आपका अंतर्मन नए अवसरों के लिए तैयार है।"
        DreamMood.CONFUSED -> "उलझन की भावना बताती है कि आप किसी निर्णय पर अभी स्पष्टता की खोज में हैं।"
        DreamMood.CALM -> "सपने की शांति दर्शाती है कि आपका अवचेतन मन गहराई से संतुलित हो रहा है।"
    }

    private fun moodPsyReflectionEn(mood: DreamMood): String = when (mood) {
        DreamMood.SCARED -> "Because you felt scared, your subconscious is asking for reassurance around something uncertain."
        DreamMood.HAPPY -> "Feeling happy inside this dream shows your mind is open and welcoming fresh momentum."
        DreamMood.CONFUSED -> "The feeling of confusion suggests you are still weighing details before choosing a clear path."
        DreamMood.CALM -> "Your calm feeling signals steady inner integration and quiet emotional readiness."
    }

    private data class FallbackCopy(
        val traditionalHi: String,
        val traditionalEn: String,
        val psychologicalHi: String,
        val psychologicalEn: String,
        val guidanceHi: String,
        val guidanceEn: String
    )

    private fun generateFallback(dreamText: String, mood: DreamMood): FallbackCopy {
        val excerpt = if (dreamText.length > 42) dreamText.take(42).trim() + "…" else dreamText
        return when (mood) {
            DreamMood.SCARED -> FallbackCopy(
                traditionalHi = "स्वप्न शास्त्र के अनुसार ऐसे अनोखे और भय उत्पन्न करने वाले स्वप्न मन को सतर्क रहने व सकारात्मक विचार अपनाने की प्रेरणा देते हैं।",
                traditionalEn = "Traditional wisdom views intense, unfamiliar dreams as protective nudges encouraging mindfulness and grounded calm.",
                psychologicalHi = "“$excerpt” से जुड़ी यह अनुभूति दिखाती है कि आपका मन हाल की किसी अनकही चिंता को सुरक्षित रूप से संसाधित कर रहा है।",
                psychologicalEn = "The imagery in “$excerpt” suggests your sleeping mind is safely processing a lingering worry or need for reassurance.",
                guidanceHi = "आज गहरी साँस लें, किसी प्रियजन से मन की बात कहें और शांत वातावरण में विश्राम करें।",
                guidanceEn = "Breathe slowly today, share what is on your mind with someone trusted, and favor calming routines."
            )
            DreamMood.HAPPY -> FallbackCopy(
                traditionalHi = "सपने में आनंद का अनुभव शुभ संकेत माना जाता है—यह सौहार्द, आशा और सकारात्मक ऊर्जा के आगमन का प्रतीक है।",
                traditionalEn = "Experiencing joy in a rare dream is traditionally seen as an auspicious ripple of goodwill and opening energy.",
                psychologicalHi = "“$excerpt” यह दर्शाता है कि आपकी कल्पनाएँ और जीवन के प्रति आशावाद भीतर ही भीतर मजबूत हो रहे हैं।",
                psychologicalEn = "“$excerpt” reflects growing optimism and your mind rehearsing moments of ease, connection, and possibility.",
                guidanceHi = "आज इस हल्की प्रसन्नता को अपने काम और बातचीत में सहजता से फैलने दें।",
                guidanceEn = "Carry this bright warmth forward into one small act of creativity or kindness today."
            )
            DreamMood.CONFUSED -> FallbackCopy(
                traditionalHi = "अनोखे व उलझन भरे स्वप्न अक्सर नए पड़ाव से पहले आत्म-चिंतन और धैर्य रखने का संकेत देते हैं।",
                traditionalEn = "Unusual, puzzling dreams classically invite pause and patient reflection before making firm commitments.",
                psychologicalHi = "“$excerpt” बताता है कि आपका अवचेतन मन कई विचारों और अनुभवों को एक साथ जोड़कर नया अर्थ गढ़ रहा है।",
                psychologicalEn = "“$excerpt” shows your subconscious weaving several daytime impressions together while searching for clarity.",
                guidanceHi = "आज हर उत्तर पाने की जल्दबाज़ी छोड़ें; मन को शांत रखने से स्पष्टता स्वयं उभरेगी।",
                guidanceEn = "Release the pressure to solve everything at once; clarity arrives naturally once your pace slows."
            )
            DreamMood.CALM -> FallbackCopy(
                traditionalHi = "शांत भाव वाला अनोखा स्वप्न मानसिक शुद्धि, स्थिरता और शुभ समय के धीरे-धीरे निकट आने का प्रतीक है।",
                traditionalEn = "A peaceful unfamiliar dream is traditionally regarded as a sign of harmony, steady poise, and quiet grace.",
                psychologicalHi = "“$excerpt” दर्शाता है कि आपका मन दिनभर के शोर से ऊपर उठकर गहरे आत्म-संतुलन में स्थित है।",
                psychologicalEn = "“$excerpt” reflects your mind settling beneath daily noise into restorative balance and quiet intuition.",
                guidanceHi = "इस शांत ऊर्जा को सहेजें और आज के निर्णयों में धैर्य व सहजता बनाए रखें।",
                guidanceEn = "Protect this serene rhythm today by choosing mindful attention over hurried multitasking."
            )
        }
    }

    private fun generateBonusReflectionHi(mood: DreamMood, matched: List<DreamSymbol>): String {
        val symbolHint = matched.firstOrNull()?.let { "विशेष रूप से ‘${it.nameHi}’ का प्रतीक " }
            ?: "यह स्वप्न अनुभव "
        return when (mood) {
            DreamMood.SCARED -> "${symbolHint}आपको डर के पीछे छिपे आत्मबल को पहचानने के लिए प्रेरित कर रहा है। रात सोने से पहले 3 बार धीमी साँस लें और कृतज्ञता के एक विचार पर ध्यान केंद्रित करें।"
            DreamMood.HAPPY -> "${symbolHint}जीवन के प्रति आपकी खुलेपन की ऊर्जा को प्रबल करता है। इस सकारात्मक तरंग को बनाए रखने के लिए आज अपनी डायरी में एक आभार वाक्य लिखें।"
            DreamMood.CONFUSED -> "${symbolHint}बताता है कि स्पष्टता बाहर के शोर में नहीं, बल्कि शांत निरीक्षण में छिपी है। अगले 24 घंटों में किसी भी निर्णय को शांत मन से परखें।"
            DreamMood.CALM -> "${symbolHint}आपके गहरे अंतर्ज्ञान और संतुलित मन की पुष्टि करता है। आज पाँच मिनट मौन रहकर अपने मन की स्वाभाविक दिशा सुनें।"
        }
    }

    private fun generateBonusReflectionEn(mood: DreamMood, matched: List<DreamSymbol>): String {
        val symbolHint = matched.firstOrNull()?.let { "Especially with '${it.nameEn}' appearing, " }
            ?: "In essence, "
        return when (mood) {
            DreamMood.SCARED -> "${symbolHint}this dream invites you to meet uncertainty with quiet courage. Before sleep tonight, take three unhurried breaths and anchor on one thing keeping you safe."
            DreamMood.HAPPY -> "${symbolHint}this reflection amplifies your readiness for warmth and renewal. Write down one gratitude note today to keep this uplifting momentum grounded."
            DreamMood.CONFUSED -> "${symbolHint}answers rarely emerge in hurry. Let your subconscious keep sorting quietly over the next day while you focus on simple, steady actions."
            DreamMood.CALM -> "${symbolHint}your intuition is speaking clearly right now. Spend five quiet minutes in stillness to notice the subtle direction already calling you forward."
        }
    }
}
