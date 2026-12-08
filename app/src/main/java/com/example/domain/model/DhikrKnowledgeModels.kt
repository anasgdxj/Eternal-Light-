package com.example.domain.model

enum class DhikrCategory(val titleArabic: String) {
    TASBIH("التسبيح والتهليل"),
    MORNING("أذكار الصباح"),
    EVENING("أذكار المساء"),
    MORNING_EVENING("أذكار الصباح والمساء"),
    PRAYER("أذكار الصلاة"),
    SLEEP("أذكار النوم"),
    ISTIGHFAR("الاستغفار والصلاة على النبي"),
    DUA("جوامع الدعاء")
}

data class DhikrPreset(
    val id: String,
    val textArabic: String,
    val virtueArabic: String,
    val sourceArabic: String,
    val defaultTarget: Int,
    val category: DhikrCategory
)

enum class HadithGrade(val labelArabic: String) {
    MUTTAFAQ_ALAYH("متفق عليه"),
    SAHIH("صحيح"),
    HASAN("حسن")
}

enum class KnowledgeCategory(val titleArabic: String) {
    ALL("الكل"),
    HADITH("الأحاديث النبوية"),
    MANNERS("الآداب والأخلاق"),
    AQIDAH("اليقين والتزكية"),
    SEERAH("السيرة والهدي")
}

data class KnowledgeEntry(
    val id: String,
    val titleArabic: String,
    val bodyArabic: String,
    val narratorArabic: String?,
    val sourceArabic: String,
    val grade: HadithGrade?,
    val category: KnowledgeCategory,
    val reflectionTipArabic: String
)

enum class ReflectionMood(val labelArabic: String) {
    SERENITY("سكينة"),
    GRATITUDE("شكر"),
    CONTEMPLATION("تدبر"),
    DUA("دعاء"),
    RESOLVE("عزيمة")
}

data class WirdHabitTemplate(
    val id: String,
    val titleArabic: String,
    val subtitleArabic: String
)
