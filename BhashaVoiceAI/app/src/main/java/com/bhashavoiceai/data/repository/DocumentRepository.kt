package com.bhashavoiceai.repository

import android.content.Context
import com.bhashavoiceai.data.local.AppDatabase
import com.bhashavoiceai.data.local.DocumentDao
import com.bhashavoiceai.data.local.DocumentEntity
import com.bhashavoiceai.domain.model.Document
import com.bhashavoiceai.domain.model.DocumentSummary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DocumentRepository(
    private val dao: DocumentDao,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    fun getAllDocuments(): Flow<List<Document>> =
        dao.getAllDocuments().map { it.toDomain() }

    fun searchDocuments(query: String): Flow<List<Document>> =
        dao.searchDocuments("%$query%").map { it.toDomain() }

    suspend fun getDocument(id: Int): Document? =
        dao.getDocumentById(id)?.toDomain()

    suspend fun saveDocument(document: Document): Long =
        withContext(dispatcher) {
            dao.insert(DocumentEntity.fromDomain(document))
        }

    suspend fun updateDocument(document: Document) =
        withContext(dispatcher) {
            dao.update(DocumentEntity.fromDomain(document))
        }

    suspend fun deleteDocument(id: Int) =
        withContext(dispatcher) {
            dao.deleteById(id)
        }

    suspend fun countDocuments(): Int = dao.count()

    companion object {
        fun create(context: Context): DocumentRepository {
            val db = AppDatabase.getDatabase(context)
            return DocumentRepository(db.documentDao())
        }
    }
}
