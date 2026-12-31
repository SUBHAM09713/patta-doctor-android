package com.subham.pattadoc

/** Names and short, general care advice for the 38 PlantVillage classes (English and Hindi). */
data class Info(val crop: String, val cropHi: String, val name: String, val nameHi: String, val healthy: Boolean, val advice: Advice)

enum class Advice { HEALTHY, FUNGAL, BACTERIAL, VIRAL, MITES }

object Diseases {
    private val CROP_HI = mapOf(
        "Apple" to "सेब", "Blueberry" to "ब्लूबेरी", "Cherry" to "चेरी", "Corn" to "मक्का", "Grape" to "अंगूर",
        "Orange" to "संतरा", "Peach" to "आड़ू", "Pepper" to "शिमला मिर्च", "Potato" to "आलू", "Raspberry" to "रास्पबेरी",
        "Soybean" to "सोयाबीन", "Squash" to "कद्दू", "Strawberry" to "स्ट्रॉबेरी", "Tomato" to "टमाटर",
    )

    // label -> (English name, Hindi name, kind)
    private val D = mapOf(
        "Apple___Apple_scab" to Triple("Apple scab", "सेब की पपड़ी (स्कैब)", Advice.FUNGAL),
        "Apple___Black_rot" to Triple("Black rot", "काला सड़न", Advice.FUNGAL),
        "Apple___Cedar_apple_rust" to Triple("Cedar apple rust", "गेरुआ (रस्ट)", Advice.FUNGAL),
        "Cherry_(including_sour)___Powdery_mildew" to Triple("Powdery mildew", "चूर्णिल आसिता (पाउडरी मिल्ड्यू)", Advice.FUNGAL),
        "Corn_(maize)___Cercospora_leaf_spot Gray_leaf_spot" to Triple("Gray leaf spot", "धूसर पत्ती धब्बा", Advice.FUNGAL),
        "Corn_(maize)___Common_rust_" to Triple("Common rust", "गेरुआ (रस्ट)", Advice.FUNGAL),
        "Corn_(maize)___Northern_Leaf_Blight" to Triple("Northern leaf blight", "उत्तरी पत्ती झुलसा", Advice.FUNGAL),
        "Grape___Black_rot" to Triple("Black rot", "काला सड़न", Advice.FUNGAL),
        "Grape___Esca_(Black_Measles)" to Triple("Esca (black measles)", "एस्का (काली खसरा)", Advice.FUNGAL),
        "Grape___Leaf_blight_(Isariopsis_Leaf_Spot)" to Triple("Leaf blight", "पत्ती झुलसा", Advice.FUNGAL),
        "Orange___Haunglongbing_(Citrus_greening)" to Triple("Citrus greening (HLB)", "सिट्रस ग्रीनिंग", Advice.BACTERIAL),
        "Peach___Bacterial_spot" to Triple("Bacterial spot", "जीवाणु धब्बा", Advice.BACTERIAL),
        "Pepper,_bell___Bacterial_spot" to Triple("Bacterial spot", "जीवाणु धब्बा", Advice.BACTERIAL),
        "Potato___Early_blight" to Triple("Early blight", "अगेती झुलसा", Advice.FUNGAL),
        "Potato___Late_blight" to Triple("Late blight", "पछेती झुलसा", Advice.FUNGAL),
        "Squash___Powdery_mildew" to Triple("Powdery mildew", "चूर्णिल आसिता (पाउडरी मिल्ड्यू)", Advice.FUNGAL),
        "Strawberry___Leaf_scorch" to Triple("Leaf scorch", "पत्ती झुलसन", Advice.FUNGAL),
        "Tomato___Bacterial_spot" to Triple("Bacterial spot", "जीवाणु धब्बा", Advice.BACTERIAL),
        "Tomato___Early_blight" to Triple("Early blight", "अगेती झुलसा", Advice.FUNGAL),
        "Tomato___Late_blight" to Triple("Late blight", "पछेती झुलसा", Advice.FUNGAL),
        "Tomato___Leaf_Mold" to Triple("Leaf mould", "पत्ती फफूंद", Advice.FUNGAL),
        "Tomato___Septoria_leaf_spot" to Triple("Septoria leaf spot", "सेप्टोरिया पत्ती धब्बा", Advice.FUNGAL),
        "Tomato___Spider_mites Two-spotted_spider_mite" to Triple("Spider mites", "मकड़ी (माइट्स)", Advice.MITES),
        "Tomato___Target_Spot" to Triple("Target spot", "लक्ष्य धब्बा (टारगेट स्पॉट)", Advice.FUNGAL),
        "Tomato___Tomato_Yellow_Leaf_Curl_Virus" to Triple("Yellow leaf curl virus", "पीला पत्ती मोड़क विषाणु", Advice.VIRAL),
        "Tomato___Tomato_mosaic_virus" to Triple("Mosaic virus", "मोज़ेक विषाणु", Advice.VIRAL),
    )

    fun info(label: String): Info {
        val crop = label.substringBefore("___").substringBefore("_(").substringBefore(",").replace("_", " ")
        val cropHi = CROP_HI[crop] ?: crop
        val d = D[label]
        return if (d == null) Info(crop, cropHi, "Healthy", "स्वस्थ", true, Advice.HEALTHY)
        else Info(crop, cropHi, d.first, d.second, false, d.third)
    }

    fun all(labels: List<String>) = labels.map { info(it) }
}
