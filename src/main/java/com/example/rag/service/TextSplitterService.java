package com.example.rag.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TextSplitterService {

    @Value("${rag.document.chunk-size:1000}")
    private int chunkSize;

    @Value("${rag.document.overlap:200}")
    private int overlap;

    /**
     * 按字符数分割文档
     */
    public List<Document> splitByCharacter(List<Document> documents) {
        List<Document> chunks = new ArrayList<>();
        
        for (Document document : documents) {
            String content = document.getContent();
            String[] parts = splitTextByCharacter(content, chunkSize, overlap);
            
            for (int i = 0; i < parts.length; i++) {
                String chunkId = document.getId() + "_chunk_" + i;
                java.util.Map<String, Object> chunkMetadata = new java.util.HashMap<>(document.getMetadata());
                chunkMetadata.put("chunkIndex", String.valueOf(i));
                chunkMetadata.put("totalChunks", String.valueOf(parts.length));
                chunkMetadata.put("splitMethod", "character");
                
                Document chunk = new Document(chunkId, parts[i], chunkMetadata);
                chunks.add(chunk);
            }
        }
        
        log.info("Split {} documents into {} chunks by character", documents.size(), chunks.size());
        return chunks;
    }

    /**
     * 按句子分割文档
     */
    public List<Document> splitBySentence(List<Document> documents) {
        List<Document> chunks = new ArrayList<>();
        
        for (Document document : documents) {
            String content = document.getContent();
            String[] sentences = content.split("(?<=[.!?])\\s+");
            List<String> parts = new ArrayList<>();
            
            StringBuilder currentChunk = new StringBuilder();
            int currentLength = 0;
            
            for (String sentence : sentences) {
                int sentenceLength = sentence.length();
                
                if (currentLength + sentenceLength > chunkSize && currentChunk.length() > 0) {
                    // 当前块已满，保存并开始新的块
                    parts.add(currentChunk.toString().trim());
                    currentChunk = new StringBuilder();
                    currentLength = 0;
                }
                
                currentChunk.append(sentence).append(" ");
                currentLength += sentenceLength + 1;
            }
            
            // 添加最后一个块
            if (currentChunk.length() > 0) {
                parts.add(currentChunk.toString().trim());
            }
            
            // 创建文档块
            for (int i = 0; i < parts.size(); i++) {
                String chunkId = document.getId() + "_chunk_" + i;
                java.util.Map<String, Object> chunkMetadata = new java.util.HashMap<>(document.getMetadata());
                chunkMetadata.put("chunkIndex", String.valueOf(i));
                chunkMetadata.put("totalChunks", String.valueOf(parts.size()));
                chunkMetadata.put("splitMethod", "sentence");
                
                Document chunk = new Document(chunkId, parts.get(i), chunkMetadata);
                chunks.add(chunk);
            }
        }
        
        log.info("Split {} documents into {} chunks by sentence", documents.size(), chunks.size());
        return chunks;
    }

    /**
     * 字符级别的文本分割
     */
    private String[] splitTextByCharacter(String text, int chunkSize, int overlap) {
        if (text.length() <= chunkSize) {
            return new String[]{text};
        }
        
        List<String> chunks = new ArrayList<>();
        int start = 0;
        
        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            String chunk = text.substring(start, end);
            chunks.add(chunk);
            
            // 计算下一个开始位置
            start = end - overlap;
            if (start >= text.length()) break;
            
            // 确保不会在单词中间分割
            while (start < text.length() && !Character.isWhitespace(text.charAt(start))) {
                start++;
            }
        }
        
        return chunks.toArray(new String[0]);
    }

    /**
     * 自适应分割 - 根据内容类型选择最佳分割策略
     */
    public List<Document> adaptiveSplit(List<Document> documents) {
        List<Document> chunks = new ArrayList<>();
        
        for (Document document : documents) {
            String content = document.getContent();
            
            // 根据文档长度选择分割策略
            if (content.length() < chunkSize) {
                chunks.add(document); // 不需要分割
            } else {
                chunks.addAll(splitByCharacter(List.of(document)));
            }
        }
        
        return chunks;
    }

    /**
     * 获取分割统计信息
     */
    public SplitStats getSplitStats(List<Document> originalDocs, List<Document> splitDocs) {
        int totalOriginalChars = originalDocs.stream()
            .mapToInt(doc -> doc.getContent().length())
            .sum();
            
        int totalSplitChars = splitDocs.stream()
            .mapToInt(doc -> doc.getContent().length())
            .sum();
            
        double avgChunkSize = splitDocs.isEmpty() ? 0 : 
            (double) totalSplitChars / splitDocs.size();
            
        return new SplitStats(
            originalDocs.size(),
            splitDocs.size(),
            totalOriginalChars,
            totalSplitChars,
            avgChunkSize
        );
    }

    /**
     * 分割统计信息数据类
     */
    public record SplitStats(
        int originalDocCount,
        int chunkCount,
        int totalOriginalChars,
        int totalSplitChars,
        double averageChunkSize
    ) {}
}