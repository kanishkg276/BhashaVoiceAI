package com.bhashavoiceai.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import java.util.Date

enum class DocumentType(val label: String) {
    BLANK("Blank"),
    LEGAL_APP("Legal Application"),
    AFFIDAVIT("Affidavit"),
    NOTICE("Notice"),
    DECLARATION("Declaration"),
    AGREEMENT("Agreement"),
    LETTER("Letter"),
    COMPLAINT("Complaint")
}

enum class Language(val code: String, val name: String) {
    MARATHI("mr", "Marathi"),
    HINDI("hi", "Hindi"),
    ENGLISH("en", "English"),
    GUJARATI("gu", "Gujarati"),
    BENGALI("bn", "Bengali"),
    TAMIL("ta", "Tamil"),
    TELUGU("te", "Telugu"),
    KANNADA("kn", "Kannada"),
    MALAYALAM("ml", "Malayalam"),
    PUNJABI("pa", "Punjabi"),
    URDU("ur", "Urdu"),
    AUTO("auto", "Auto-detect")
}

data class Document(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String = "",
    val content: String = "",
    val documentType: String = DocumentType.BLANK.label,
    val language: String = Language.ENGLISH.code,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val wordCount: Int = 0,
    val isDraft: Boolean = true
) {
    fun withContent(content: String): Document =
        copy(content = content, updatedAt = System.currentTimeMillis(), wordCount = content.split("\\s+".toRegex()).filter { it.isNotEmpty() }.size)
}

data class DocumentSummary(
    val id: Int,
    val title: String,
    val preview: String,
    val updatedAt: Long,
    val wordCount: Int
)
