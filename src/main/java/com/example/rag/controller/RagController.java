package com.example.rag.controller;

import com.example.rag.service.RagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/rag")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class RagController {

    private final RagService ragService;

    /**
     * 上传单个文档并进行查询
     */
    @PostMapping("/query-with-document")
    public ResponseEntity<RagService.RagResponse> queryWithDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("query") String query) {
        
        try {
            log.info("Processing query with document upload: {}", query);
            RagService.RagResponse response = ragService.processAndQuery(file, query);
            return ResponseEntity.ok(response);
            
        } catch (IOException e) {
            log.error("Failed to process document", e);
            return ResponseEntity.badRequest()
                .body(createErrorResponse("文档处理失败: " + e.getMessage()));
        } catch (Exception e) {
            log.error("Failed to process RAG query", e);
            return ResponseEntity.internalServerError()
                .body(createErrorResponse("处理查询时发生错误: " + e.getMessage()));
        }
    }

    /**
     * 查询已存储的文档
     */
    @PostMapping("/query")
    public ResponseEntity<RagService.RagResponse> query(@RequestBody QueryRequest request) {
        try {
            log.info("Processing query: {}", request.getQuery());
            RagService.RagResponse response = ragService.queryDocuments(request.getQuery());
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Failed to process query", e);
            return ResponseEntity.internalServerError()
                .body(createErrorResponse("处理查询时发生错误: " + e.getMessage()));
        }
    }

    /**
     * 批量上传文档
     */
    @PostMapping("/upload-documents")
    public ResponseEntity<RagService.ProcessingResult> uploadDocuments(
            @RequestParam("files") List<MultipartFile> files) {
        
        try {
            log.info("Uploading {} documents", files.size());
            RagService.ProcessingResult result = ragService.processMultipleDocuments(files);
            return ResponseEntity.ok(result);
            
        } catch (IOException e) {
            log.error("Failed to upload documents", e);
            return ResponseEntity.badRequest()
                .body(createProcessingError("文档上传失败: " + e.getMessage()));
        } catch (Exception e) {
            log.error("Failed to process documents", e);
            return ResponseEntity.internalServerError()
                .body(createProcessingError("处理文档时发生错误: " + e.getMessage()));
        }
    }

    /**
     * 上传单个文档
     */
    @PostMapping("/upload-document")
    public ResponseEntity<RagService.ProcessingResult> uploadDocument(
            @RequestParam("file") MultipartFile file) {
        
        try {
            log.info("Uploading document: {}", file.getOriginalFilename());
            RagService.ProcessingResult result = ragService.processMultipleDocuments(List.of(file));
            return ResponseEntity.ok(result);
            
        } catch (IOException e) {
            log.error("Failed to upload document", e);
            return ResponseEntity.badRequest()
                .body(createProcessingError("文档上传失败: " + e.getMessage()));
        } catch (Exception e) {
            log.error("Failed to process document", e);
            return ResponseEntity.internalServerError()
                .body(createProcessingError("处理文档时发生错误: " + e.getMessage()));
        }
    }

    /**
     * 获取系统状态
     */
    @GetMapping("/status")
    public ResponseEntity<RagService.SystemStatus> getStatus() {
        try {
            RagService.SystemStatus status = ragService.getStatus();
            return ResponseEntity.ok(status);
        } catch (Exception e) {
            log.error("Failed to get system status", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 清空知识库
     */
    @DeleteMapping("/clear")
    public ResponseEntity<String> clearKnowledgeBase() {
        try {
            ragService.clearKnowledgeBase();
            return ResponseEntity.ok("知识库已清空");
        } catch (Exception e) {
            log.error("Failed to clear knowledge base", e);
            return ResponseEntity.internalServerError()
                .body("清空知识库时发生错误: " + e.getMessage());
        }
    }

    /**
     * 获取支持的文件类型
     */
    @GetMapping("/supported-types")
    public ResponseEntity<List<String>> getSupportedFileTypes() {
        return ResponseEntity.ok(ragService.getDocumentLoaderService().getSupportedFileTypes());
    }

    /**
     * 健康检查端点
     */
    @GetMapping("/health")
    public ResponseEntity<HealthResponse> healthCheck() {
        try {
            RagService.SystemStatus status = ragService.getStatus();
            HealthResponse health = HealthResponse.builder()
                .status("UP")
                .embeddingService(status.isEmbeddingServiceHealthy() ? "UP" : "DOWN")
                .vectorStore(status.isVectorStoreHealthy() ? "UP" : "DOWN")
                .totalDocuments(status.getTotalDocuments())
                .build();
            return ResponseEntity.ok(health);
        } catch (Exception e) {
            log.error("Health check failed", e);
            HealthResponse health = HealthResponse.builder()
                .status("DOWN")
                .message(e.getMessage())
                .build();
            return ResponseEntity.status(503).body(health);
        }
    }

    /**
     * 创建错误响应
     */
    private RagService.RagResponse createErrorResponse(String message) {
        return RagService.RagResponse.builder()
            .answer(message)
            .processingTimeMs(0)
            .build();
    }

    /**
     * 创建处理错误响应
     */
    private RagService.ProcessingResult createProcessingError(String message) {
        return RagService.ProcessingResult.builder()
            .totalDocuments(0)
            .successRate(0.0)
            .build();
    }

    /**
     * 查询请求数据类
     */
    public static class QueryRequest {
        private String query;

        // Getters and Setters
        public String getQuery() {
            return query;
        }

        public void setQuery(String query) {
            this.query = query;
        }
    }

    /**
     * 健康检查响应数据类
     */
    public static class HealthResponse {
        private String status;
        private String embeddingService;
        private String vectorStore;
        private long totalDocuments;
        private String message;

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private HealthResponse response = new HealthResponse();

            public Builder status(String status) {
                response.status = status;
                return this;
            }

            public Builder embeddingService(String service) {
                response.embeddingService = service;
                return this;
            }

            public Builder vectorStore(String store) {
                response.vectorStore = store;
                return this;
            }

            public Builder totalDocuments(long total) {
                response.totalDocuments = total;
                return this;
            }

            public Builder message(String message) {
                response.message = message;
                return this;
            }

            public HealthResponse build() {
                return response;
            }
        }

        // Getters
        public String getStatus() { return status; }
        public String getEmbeddingService() { return embeddingService; }
        public String getVectorStore() { return vectorStore; }
        public long getTotalDocuments() { return totalDocuments; }
        public String getMessage() { return message; }
    }
}