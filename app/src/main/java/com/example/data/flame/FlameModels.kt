package com.example.data.flame

data class FlameLogEntry(
    val id: Long = System.currentTimeMillis(),
    val timestamp: Long = System.currentTimeMillis(),
    val title: String,
    val change: Double,
    val resultingScore: Double,
    val reason: String,
    val details: String = "",
    val isRetroactiveEstimate: Boolean = false,
    val actionCount: Int = 1
)

data class StrikeRegistrationResult(
    val penaltyDeducted: Double,
    val ruleApplied: String, // "RETROACTIVE", "SINGLE_STRIKE", "DOUBLE_STRIKE", "MULTI_STRIKE_COMBO", "EXTREME_OVERLOAD"
    val shieldGranted: String = "", // "3_DAYS_MANUAL", "7_DAYS_AUTO", ""
    val cryoBonusApplied: Double = 0.0
)

data class DateRangeConfig(
    val startDate: String,
    val endDate: String,
    val isCustom: Boolean = false
)

data class StreakRecalculationConfig(
    val globalStartDate: String,
    val globalEndDate: String,
    val inactivityRange: DateRangeConfig? = null,
    val strikesRange: DateRangeConfig? = null,
    val girlRange: DateRangeConfig? = null,
    val deflameRange: DateRangeConfig? = null,
    val girlPerMonth: Int = 0,
    val deflamePerMonth: Int = 0
)

data class FlameRecalculationResult(
    val startDate: String,
    val todayDate: String,
    val endDate: String = todayDate,
    val daysElapsed: Int,
    val inactivityStartDate: String = startDate,
    val inactivityEndDate: String = endDate,
    val inactivityPointsAdded: Double,
    val strikesStartDate: String = startDate,
    val strikesEndDate: String = endDate,
    val totalStrikesCount: Int,
    val totalDeductions: Double,
    val girlStartDate: String = startDate,
    val girlEndDate: String = endDate,
    val girlDaysElapsed: Int = daysElapsed,
    val girlPerMonth: Int = 0,
    val girlPressesCount: Int = 0,
    val girlPointsPerPress: Double = 3.0,
    val girlPointsDeducted: Double = 0.0,
    val deflameStartDate: String = startDate,
    val deflameEndDate: String = endDate,
    val deflameDaysElapsed: Int = daysElapsed,
    val deflamePerMonth: Int = 0,
    val deflamePressesCount: Int = 0,
    val deflamePointsDeducted: Double = 0.0,
    val resultingScore: Double,
    val estimatedPeakScore: Double = resultingScore,
    val totalExtinguishedPoints: Double = totalDeductions + girlPointsDeducted + deflamePointsDeducted
)

enum class ActiveShieldType(val labelAr: String, val labelEn: String) {
    NONE("لا يوجد درع نشط", "No Active Shield"),
    SHIELD_24H("درع الـ 24 ساعة", "24h Shield"),
    SHIELD_48H("درع الـ 48 ساعة", "48h Shield"),
    SHIELD_72H("درع الـ 72 ساعة", "72h Shield"),
    SHIELD_7D_AUTO("درع الـ 7 أيام التلقائي", "7-Day Auto Shield")
}
