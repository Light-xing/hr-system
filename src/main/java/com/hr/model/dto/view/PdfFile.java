package com.hr.model.dto.view;

/** PDF 下载文件视图。 */
public class PdfFile {
    private String fileName;
    private byte[] content;

    public PdfFile() {
    }

    public PdfFile(String fileName, byte[] content) {
        this.fileName = fileName;
        this.content = content;
    }

    public String getFileName() { return fileName; }

    public void setFileName(String fileName) { this.fileName = fileName; }

    public byte[] getContent() { return content; }

    public void setContent(byte[] content) { this.content = content; }
}
