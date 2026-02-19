package com.example.rag.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RagService {

    private final DocumentLoaderService documentLoaderService;
    private final TextSplitterService textSplitterService;
    private final EmbeddingService embeddingService;
    private final VectorStoreService vectorStoreService;
    private final ChatClient chatClient;

    // Getter方法用于外部访问
    public DocumentLoaderService getDocumentLoaderService() {
        return documentLoaderService;
    }

    @Value("${rag.retrieval.top-k:4}")
    private int topK;

    @Value("${rag.retrieval.similarity-threshold:0.01}")
    private double similarityThreshold;

    /**
     * 完整的RAG流程：上传文档 -> 处理 -> 存储 -> 查询回答
     */
    public RagResponse processAndQuery(MultipartFile file, String query) throws IOException {
        // 1. 加载文档
        List<Document> documents = documentLoaderService.loadDocuments(file);
        log.info("Loaded {} documents", documents.size());

        // 2. 分割文档
        List<Document> chunks = textSplitterService.adaptiveSplit(documents);
        log.info("Split into {} chunks", chunks.size());

        // 3. 存储到向量数据库
        vectorStoreService.storeDocuments(chunks);
        log.info("Stored documents in vector store");

        // 4. 执行查询
        return queryDocuments(query);
    }

    /**
     * 查询已存储的文档并生成回答
     */
    public RagResponse queryDocuments(String query) {
        long startTime = System.currentTimeMillis();
        
        try {
            // 1. 检索相关文档
            List<Document> relevantDocuments = vectorStoreService.searchDocuments(
                query, topK, similarityThreshold);
            
            log.info("Retrieved {} relevant documents", relevantDocuments.size());

            // 2. 构建上下文
            String context = buildContext(relevantDocuments);
            
            // 3. 生成回答
            String answer = generateAnswer(query, context, relevantDocuments);
            
            long processingTime = System.currentTimeMillis() - startTime;
            
            // 4. 返回结果
            return RagResponse.builder()
                .query(query)
                .answer(answer)
                .relevantDocuments(relevantDocuments.stream()
                    .map(this::convertToSimpleDocument)
                    .collect(Collectors.toList()))
                .processingTimeMs(processingTime)
                .timestamp(LocalDateTime.now())
                .build();
                
        } catch (Exception e) {
            log.error("Error processing RAG query", e);
            throw new RuntimeException("Failed to process RAG query", e);
        }
    }

    /**
     * 批量处理多个文档
     */
    public ProcessingResult processMultipleDocuments(List<MultipartFile> files) throws IOException {
        List<Document> allDocuments = new ArrayList<>();
        List<String> processedFiles = new ArrayList<>();
        List<String> failedFiles = new ArrayList<>();

        for (MultipartFile file : files) {
            try {
                List<Document> documents = documentLoaderService.loadDocuments(file);
                List<Document> chunks = textSplitterService.adaptiveSplit(documents);
                vectorStoreService.storeDocuments(chunks);
                
                allDocuments.addAll(chunks);
                processedFiles.add(file.getOriginalFilename());
                log.info("Successfully processed file: {}", file.getOriginalFilename());
                
            } catch (Exception e) {
                log.error("Failed to process file: {}", file.getOriginalFilename(), e);
                failedFiles.add(file.getOriginalFilename());
            }
        }

        return ProcessingResult.builder()
            .totalDocuments(allDocuments.size())
            .processedFiles(processedFiles)
            .failedFiles(failedFiles)
            .successRate((double) processedFiles.size() / files.size())
            .build();
    }

    /**
     * 构建检索到的文档上下文
     */
    private String buildContext(List<Document> documents) {
        if (documents.isEmpty()) {
            return "未找到相关文档内容。";
        }

        StringBuilder context = new StringBuilder();
        context.append("基于以下文档内容回答问题：\n\n");

        for (int i = 0; i < documents.size(); i++) {
            Document doc = documents.get(i);
            context.append(String.format("[文档 %d]\n", i + 1));
            context.append("来源: ").append(doc.getMetadata().getOrDefault("fileName", "未知")).append("\n");
            context.append("内容: ").append(doc.getContent()).append("\n\n");
        }

        return context.toString();
    }

    /**
     * 使用LLM生成回答
     */
    private String generateAnswer(String query, String context, List<Document> documents) {
        try {
            // 构建系统提示词
            String systemPrompt = """
                你是一个智能助手，请基于提供的文档内容准确回答用户问题。
                回答要求：
                1. 严格基于提供的文档内容，不要编造信息
                2. 如果文档中没有相关信息，请明确说明
                3. 回答应简洁明了，重点突出
                4. 可以引用文档中的具体内容作为支撑
                """;

            // 构建用户提示词
            String userPrompt = String.format("""
                问题：%s
                
                参考文档：
                %s
                """, query, context);

            // 创建消息列表
            List<org.springframework.ai.chat.messages.Message> messages = List.of(
                new org.springframework.ai.chat.messages.SystemMessage(systemPrompt),
                new org.springframework.ai.chat.messages.UserMessage(userPrompt)
            );

            // 创建Prompt并发送给ChatClient
            org.springframework.ai.chat.prompt.Prompt prompt = new org.springframework.ai.chat.prompt.Prompt(messages);
            org.springframework.ai.chat.ChatResponse response = chatClient.call(prompt);

            // 提取回答
            return response.getResult().getOutput().getContent();

        } catch (Exception e) {
            log.error("Failed to generate answer", e);
            return "抱歉，生成回答时出现错误：" + e.getMessage();
        }
    }

    /**
     * 转换为简化文档对象（用于响应）
     */
    private SimpleDocument convertToSimpleDocument(Document document) {
        Map<String, Object> simpleMetadata = new HashMap<>();
        simpleMetadata.put("fileName", document.getMetadata().getOrDefault("fileName", ""));
        simpleMetadata.put("chunkIndex", document.getMetadata().getOrDefault("chunkIndex", ""));
        simpleMetadata.put("similarity", document.getMetadata().getOrDefault("similarity", ""));
        
        return SimpleDocument.builder()
            .id(document.getId())
            .content(document.getContent())
            .metadata(simpleMetadata)
            .build();
    }

    /**
     * 清理向量存储
     */
    public void clearKnowledgeBase() {
        vectorStoreService.clearAllDocuments();
        log.info("Knowledge base cleared");
    }

    /**
     * 获取系统状态
     */
    public SystemStatus getStatus() {
        boolean embeddingHealthy = embeddingService.isEmbeddingServiceHealthy();
        boolean vectorStoreHealthy = vectorStoreService.isVectorStoreHealthy();
        
        return SystemStatus.builder()
            .embeddingServiceHealthy(embeddingHealthy)
            .vectorStoreHealthy(vectorStoreHealthy)
            .totalDocuments(vectorStoreService.getStatistics().totalDocuments())
            .lastUpdated(vectorStoreService.getStatistics().lastUpdated())
            .build();
    }

    /**
     * RAG响应数据类
     */
    public static class RagResponse {
        private String query;
        private String answer;
        private List<SimpleDocument> relevantDocuments;
        private long processingTimeMs;
        private LocalDateTime timestamp;

        // 构造器、getter、setter...
        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private RagResponse response = new RagResponse();

            public Builder query(String query) {
                response.query = query;
                return this;
            }

            public Builder answer(String answer) {
                response.answer = answer;
                return this;
            }

            public Builder relevantDocuments(List<SimpleDocument> documents) {
                response.relevantDocuments = documents;
                return this;
            }

            public Builder processingTimeMs(long time) {
                response.processingTimeMs = time;
                return this;
            }

            public Builder timestamp(LocalDateTime timestamp) {
                response.timestamp = timestamp;
                return this;
            }

            public RagResponse build() {
                return response;
            }
        }

        // Getters
        public String getQuery() { return query; }
        public String getAnswer() { return answer; }
        public List<SimpleDocument> getRelevantDocuments() { return relevantDocuments; }
        public long getProcessingTimeMs() { return processingTimeMs; }
        public LocalDateTime getTimestamp() { return timestamp; }
    }

    /**
     * 简化文档类
     */
    public static class SimpleDocument {
        private String id;
        private String content;
        private Map<String, Object> metadata;

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private SimpleDocument document = new SimpleDocument();

            public Builder id(String id) {
                document.id = id;
                return this;
            }

            public Builder content(String content) {
                document.content = content;
                return this;
            }

            public Builder metadata(Map<String, Object> metadata) {
                document.metadata = metadata;
                return this;
            }

            public SimpleDocument build() {
                return document;
            }
        }

        // Getters
        public String getId() { return id; }
        public String getContent() { return content; }
        public Map<String, Object> getMetadata() { return metadata; }
    }

    /**
     * 处理结果数据类
     */
    public static class ProcessingResult {
        private int totalDocuments;
        private List<String> processedFiles;
        private List<String> failedFiles;
        private double successRate;

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private ProcessingResult result = new ProcessingResult();

            public Builder totalDocuments(int total) {
                result.totalDocuments = total;
                return this;
            }

            public Builder processedFiles(List<String> files) {
                result.processedFiles = files;
                return this;
            }

            public Builder failedFiles(List<String> files) {
                result.failedFiles = files;
                return this;
            }

            public Builder successRate(double rate) {
                result.successRate = rate;
                return this;
            }

            public ProcessingResult build() {
                return result;
            }
        }

        // Getters
        public int getTotalDocuments() { return totalDocuments; }
        public List<String> getProcessedFiles() { return processedFiles; }
        public List<String> getFailedFiles() { return failedFiles; }
        public double getSuccessRate() { return successRate; }
    }

    /**
     * 系统状态数据类
     */
    public static class SystemStatus {
        private boolean embeddingServiceHealthy;
        private boolean vectorStoreHealthy;
        private long totalDocuments;
        private long lastUpdated;

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private SystemStatus status = new SystemStatus();

            public Builder embeddingServiceHealthy(boolean healthy) {
                status.embeddingServiceHealthy = healthy;
                return this;
            }

            public Builder vectorStoreHealthy(boolean healthy) {
                status.vectorStoreHealthy = healthy;
                return this;
            }

            public Builder totalDocuments(long total) {
                status.totalDocuments = total;
                return this;
            }

            public Builder lastUpdated(long updated) {
                status.lastUpdated = updated;
                return this;
            }

            public SystemStatus build() {
                return status;
            }
        }

        // Getters
        public boolean isEmbeddingServiceHealthy() { return embeddingServiceHealthy; }
        public boolean isVectorStoreHealthy() { return vectorStoreHealthy; }
        public long getTotalDocuments() { return totalDocuments; }
        public long getLastUpdated() { return lastUpdated; }
    }
}