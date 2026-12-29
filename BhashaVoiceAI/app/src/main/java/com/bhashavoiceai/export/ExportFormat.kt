package com.bhashavoiceai.export

enum class ExportFormat {
    PDF("pdf", "application/pdf", ".pdf"),
    DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", ".docx"),
    TXT("txt", "text/plain; charset=utf-8", ".txt");

    val ext: String
    val mime: String
    val fileExt: String

    constructor(ext: String, mime: String, fileExt: String) {
        this.ext = ext
        this.mime = mime
        this.fileExt = fileExt
    }
}
