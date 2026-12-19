package com.example.data.model

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import java.text.DecimalFormat

@Entity(tableName = "individuals")
data class Individual(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fullName: String,
    val type: String, // "M", "G", "TS", "FG"
    val length: Double,
    val width: Double,
    val size: Double, // length * width
    val sScore: Double,
    val fScore: Double,
    val cScore: Double,
    val boost: Double, // (sScore + fScore + cScore) + (size / 100.0)
    val strikeCount: Int = 0,
    val phoneNumber: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val firstStrikeLat: Double? = null,
    val firstStrikeLng: Double? = null,
    val firstStrikePlaceName: String = "",
    val sTags: String = "",
    val cTags: String = "",
    val fTags: String = "",
    val dType: String = "",
    val syncId: String = ""
) {
    // Score = boost * strikeCount (النتيجة = ضرب boost في strike)
    val totalScore: Double
        get() = calculateTotalScore(boost, strikeCount)

    val hasFirstStrikeLocation: Boolean
        get() = firstStrikeLat != null &&
            firstStrikeLng != null &&
            firstStrikeLat.isFinite() &&
            firstStrikeLng.isFinite()

    companion object {
        val VALID_TYPES = listOf("M", "G", "TS", "FG")

        val DTYPE_PRESETS = listOf(
            "Straight",
            "High Straight",
            "Curved Up",
            "Reverse Curve",
            "Mechrhoom",
            "Curved Up Mechrhoom",
            "Reverse Curve Mechrhoom",
            "C-Shaped",
            "Digger",
            "Crazy Wide",
            "Micro"
        )

        val S_SCORE_BUTTONS = listOf("MTH", "DPTHR", "HRDCORE", "PSS", "CMTH", "SBALL")
        val C_SCORE_BUTTONS = listOf("CINM", "CINA", "CINLPS", "CINTHR", "COVRA", "CONFLR", "CINFACE")
        val F_SCORE_BUTTONS = listOf("DGS", "LGR", "SBS", "RCB", "NCB", "Hldg FTF", "Hardcore", "STND", "STNDRIDER")

        private val df = DecimalFormat("#.##")

        fun parseScoreTags(raw: String, allowedButtons: List<String>): Set<String> {
            if (raw.isBlank()) return emptySet()
            val allowed = allowedButtons.toSet()
            return raw.split(",")
                .map { it.trim() }
                .filter { it in allowed }
                .toSet()
        }

        fun encodeScoreTags(selected: Set<String>, orderedButtons: List<String>): String {
            return orderedButtons.filter { it in selected }.joinToString(",")
        }

        fun calculateSize(length: Double, width: Double): Double {
            return (length * width * 100.0).toLong() / 100.0
        }

        fun calculateBoost(sScore: Double, fScore: Double, cScore: Double, size: Double): Double {
            val totalScore = sScore + fScore + cScore
            val sizeComponent = size / 100.0
            return ((totalScore + sizeComponent) * 100.0).toLong() / 100.0
        }

        fun calculateTotalScore(boost: Double, strikes: Int): Double {
            return ((boost * strikes) * 100.0).toLong() / 100.0
        }

        fun formatNumber(value: Double): String {
            return df.format(value)
        }
    }
}
