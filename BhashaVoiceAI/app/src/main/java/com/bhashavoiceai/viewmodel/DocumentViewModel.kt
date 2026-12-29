package com.bhashavoiceai.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bhashavoiceai.audio.RecordingSession
import com.bhashavoiceai.domain.model.Document
import com.bhashavoiceai.domain.model.DocumentType
import com.bhashavoiceai.domain.model.Language
import com.bhashavoiceai.domain.model.RecognitionResult
import com.bhashavoiceai.domain.model.VoiceCommand
import com.bhashavoiceai.repository.DocumentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DocumentViewModel(
    application: Application,
    private val repository: DocumentRepository
) : AndroidViewModel(application) {

    // UI state
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // Documents library
    private val _documents = MutableStateFlow(List<Document>())
    val documents: StateFlow<List<Document>> = _documents.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    var recordingSession: RecordingSession? = null
    var currentDocumentId: Int? = null

    init {
        loadDocuments()
    }

    fun setRecordingSession(session: RecordingSession) {
        recordingSession = session
    }

    // ---- Recording control ----
    fun startRecording() {
        recordingSession?.start()
        _uiState.value = _uiState.value.copy(isRecording = true, recordingText = "")
    }

    fun pauseRecording() {
        recordingSession?.pause()
        _uiState.value = _uiState.value.copy(isRecording = false, isPaused = true)
    }

    fun resumeRecording() {
        recordingSession?.resume()
        _uiState.value = _uiState.value.copy(isRecording = true, isPaused = false)
    }

    fun stopRecording(): String {
        val duration = recordingSession?.stop() ?: "00:00"
        _uiState.value = _uiState.value.copy(isRecording = false, isPaused = false)
        return duration
    }

    fun resetRecording() {
        recordingSession?.reset()
        _uiState.value = _uiState.value.copy(isRecording = false, isPaused = false, recordingText = "")
    }

    // ---- Transcription handling ----
    fun onTranscriptionResult(result: RecognitionResult) {
        val text = result.text.trim()
        if (text.isEmpty()) return
        val current = _uiState.value.recordingText
        val newText = if (current.isNotEmpty() && !current.endsWith(" ")) current + " " else current
        _uiState.value = _uiState.value.copy(recordingText = newText + text)
    }

    fun onVoiceCommand(cmd: VoiceCommand) {
        when (cmd.type) {
            com.bhashavoiceai.domain.model.CommandType.NEW_PARAGRAPH ->
                _uiState.value = _uiState.value.copy(recordingText = _uiState.value.recordingText + "\n\n")
            com.bhashavoiceai.domain.model.CommandType.NEW_LINE ->
                _uiState.value = _uiState.value.copy(recordingText = _uiState.value.recordingText + "\n")
            com.bhashavoiceai.domain.model.CommandType.FULL_STOP ->
                _uiState.value = _uiState.value.copy(recordingText = _uiState.value.recordingText + ".")
            com.bhashavoiceai.domain.model.CommandType.COMMA ->
                _uiState.value = _uiState.value.copy(recordingText = _uiState.value.recordingText + ",")
            com.bhashavoiceai.domain.model.CommandType.COLON ->
                _uiState.value = _uiState.value.copy(recordingText = _uiState.value.recordingText + ":")
            com.bhashavoiceai.domain.model.CommandType.SEMICOLON ->
                _uiState.value = _uiState.value.copy(recordingText = _uiState.value.recordingText + ";")
            com.bhashavoiceai.domain.model.CommandType.QUESTION_MARK ->
                _uiState.value = _uiState.value.copy(recordingText = _uiState.value.recordingText + "?")
            else -> { /* ignore unknown */ }
        }
    }

    fun updateRecordingText(text: String) {
        _uiState.value = _uiState.value.copy(recordingText = text)
    }

    // ---- Documents ----
    fun loadDocuments() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.getAllDocuments().collect { docs ->
                    _documents.value = docs
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun searchDocuments(query: String) {
        viewModelScope.launch {
            repository.searchDocuments(query).collect { docs ->
                _documents.value = docs
            }
        }
    }

    suspend fun saveCurrentDocument(title: String, content: String, docType: String, lang: String): Long {
        val doc = Document(
            id = currentDocumentId ?: 0,
            title = title,
            content = content,
            documentType = docType,
            language = lang
        )
        val newId = repository.saveDocument(doc)
        currentDocumentId = newId.toInt()
        loadDocuments()
        return newId
    }

    suspend fun deleteDocument(id: Int) {
        repository.deleteDocument(id)
        loadDocuments()
        if (currentDocumentId == id) currentDocumentId = null
    }

    suspend fun getDocument(id: Int): Document? = repository.getDocument(id)

    fun showMessage(msg: String) { _message.value = msg }
    fun clearMessage() { _message.value = null }
}

data class UiState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val recordingText: String = "",
    val selectedLanguage: Language = Language.ENGLISH,
    val selectedDocumentType: DocumentType = DocumentType.BLANK,
    val documentTitle: String = "",
    val durationText: String = "00:00"
)
