package com.bhashavoiceai.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.bhashavoiceai.domain.model.Document

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val documentType: String,
    val language: String,
    val createdAt: Long,
    val updatedAt: Long,
    val wordCount: Int,
    val isDraft: Boolean
) {
    fun toDomain(): com.bhashavoiceai.domain.model.Document =
        com.bhashavoiceai.domain.model.Document(
            id = id,
            title = title,
            content = content,
            documentType = documentType,
            language = language,
            createdAt = createdAt,
            updatedAt = updatedAt,
            wordCount = wordCount,
            isDraft = isDraft
        )

    companion object {
        fun fromDomain(d: com.bhashavoiceai.domain.model.Document): DocumentEntity =
            DocumentEntity(
                id = d.id,
                title = d.title,
                content = d.content,
                documentType = d.documentType,
                language = d.language,
                createdAt = d.createdAt,
                updatedAt = d.updatedAt,
                wordCount = d.wordCount,
                isDraft = d.isDraft
            )
    }
}
