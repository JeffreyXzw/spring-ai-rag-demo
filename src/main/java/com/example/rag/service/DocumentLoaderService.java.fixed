package com.example.rag.service;

import com.example.rag.model.DocumentMetadata;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.Parser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.ai.document.Document;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class DocumentLoaderService {

    private final Path uploadDir = Paths.get("uploads");

    public DocumentLoaderService() {
        try {
            Files.createDirectories(uploadDir);
        } catch (IOException e) {
            log.error("Failed to create upload directory", e);
        }
    }

    /**
     * 从MultipartFile加载文档
     */
    public List<Document> loadDocuments(MultipartFile file) throws IOException {
        // 保存文件到临时位置
        Path tempFile = uploadDir.resolve(file.getOriginalFilename());
        Files.write(tempFile, file.getBytes());
        
        try {
            return loadDocumentsFromPath(tempFile.toString());
        } finally {
            // 清理临时文件
            Files.deleteIfExists(tempFile);
        }
    }

    /**
     * 从文件路径加载文档
     */
    public List<Document> loadDocumentsFromPath(String filePath) throws IOException {
        File file = new File(filePath);
        Resource resource = new UrlResource(file.toURI());
        
        DocumentMetadata metadata = createMetadata(file);
        
        // 使用Tika解析文档
        Parser parser = new AutoDetectParser();
        BodyContentHandler handler = new BodyContentHandler(-1); // -1表示不限制内容大小
        Metadata tikaMetadata = new Metadata();
        ParseContext context = new ParseContext();
        
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(Files.readAllBytes(file.toPath()))) {
            parser.parse(inputStream, handler, tikaMetadata, context);
            
            String content = handler.toString();
            
            // 创建Spring AI Document对象
            Map<String, Object> documentMetadata = Map.of(
                "fileName", metadata.getFileName(),
                "fileType", metadata.getFileType(),
                "fileSize", metadata.getFileSize().toString(),
                "uploadTime", metadata.getUploadTime().toString(),
                "sourcePath", metadata.getSourcePath()
            );
            
            Document document = new Document(metadata.getId(), content, documentMetadata);
            
            log.info("Successfully loaded document: {}", metadata.getFileName());
            return List.of(document);
            
        } catch (Exception e) {
            log.error("Failed to parse document: {}", filePath, e);
            throw new IOException("Failed to parse document", e);
        }
    }

    /**
     * 批量加载多个文档
     */
    public List<Document> loadMultipleDocuments(List<MultipartFile> files) throws IOException {
        List<Document> allDocuments = new ArrayList<>();
        
        for (MultipartFile file : files) {
            List<Document> documents = loadDocuments(file);
            allDocuments.addAll(documents);
        }
        
        log.info("Loaded {} documents in total", allDocuments.size());
        return allDocuments;
    }

    /**
     * 创建文档元数据
     */
    private DocumentMetadata createMetadata(File file) {
        DocumentMetadata metadata = new DocumentMetadata();
        metadata.setFileName(file.getName());
        metadata.setFileType(getFileType(file));
        metadata.setFileSize(file.length());
        metadata.setSourcePath(file.getAbsolutePath());
        return metadata;
    }

    /**
     * 获取文件类型
     */
    private String getFileType(File file) {
        String fileName = file.getName();
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex > 0) {
            return fileName.substring(lastDotIndex + 1).toLowerCase();
        }
        return "unknown";
    }

    /**
     * 支持的文件类型
     */
    public List<String> getSupportedFileTypes() {
        return List.of("pdf", "txt", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "html", "xml");
    }
}