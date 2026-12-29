package com.bhashavoiceai.security

import com.bhashavoiceai.domain.model.Document

/**
 * Wraps document content with AES-256-GCM encryption before persistence.
 * Legal documents are stored encrypted at rest; only decrypted in memory during editing.
 */
class EncryptedDocumentStore(private val security: SecurityManager) {

    fun encrypt(document: Document): Document {
        return if (document.content.isNotEmpty()) {
            document.copy(content = security.encryptDocument(document.content))
        } else document
    }

    fun decrypt(document: Document): Document {
        return if (document.content.isNotEmpty()) {
            try {
                document.copy(content = security.decryptDocument(document.content))
            } catch (e: Exception) {
                // If decryption fails, return as-is (may be unencrypted legacy content)
                document
            }
        } else document
    }
}
