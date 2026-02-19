package com.example.rag.model;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class DocumentMetadata {
    private String id;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private LocalDateTime uploadTime;
    private String sourcePath;
    
    public DocumentMetadata() {
        this.id = java.util.UUID.randomUUID().toString();
        this.uploadTime = LocalDateTime.now();
    }
}