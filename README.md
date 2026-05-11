# Spring AI RAG 应用

这是一个使用Spring AI框架实现的检索增强生成(RAG)应用，支持文档上传、向量化存储和智能问答功能。

## 功能特性

- 📄 **多格式文档支持**: PDF、TXT、DOC、DOCX、XLS、XLSX、PPT、PPTX、HTML、XML等
- 🔍 **智能文档分割**: 支持按字符、Token、句子等多种方式分割文档
- 🧠 **向量嵌入**: 集成OpenAI Embeddings进行语义向量化
- 💾 **向量存储**: 使用PGVector进行高效的相似性搜索
- 💬 **智能问答**: 基于检索到的相关文档生成准确回答
- 🌐 **RESTful API**: 提供完整的HTTP API接口

## 技术栈

- **Spring Boot 3.2.0**
- **Spring AI 0.8.1**
- **PostgreSQL + PGVector**
- **OpenAI API**
- **Apache Tika** (文档解析)
- **Lombok**

## 快速开始

### 1. 环境准备

确保安装了以下软件：
- Java 17+
- Maven 3.8+
- PostgreSQL 14+
- PGVector扩展

### 2. 数据库配置

```sql
-- 创建数据库
CREATE DATABASE rag_db;

-- 连接到数据库并安装PGVector扩展
\c rag_db
CREATE EXTENSION IF NOT EXISTS vector;
```

### 3. 配置环境变量

```bash
export OPENAI_API_KEY=your-openai-api-key
```

### 4. 构建和运行

```bash
# 克隆项目
git clone <repository-url>
cd spring-ai-rag

# 构建项目
mvn clean package

# 运行应用
mvn spring-boot:run
```

应用将在 `http://localhost:8080` 启动。

## API 接口

### 上传文档并查询

```bash
curl -X POST "http://localhost:8080/api/rag/query-with-document" \
  -F "file=@sample.pdf" \
  -F "query=文档的主要内容是什么？"
```

### 查询已存储的文档

```bash
curl -X POST "http://localhost:8080/api/rag/query" \
  -H "Content-Type: application/json" \
  -d '{"query": "请解释Spring AI的核心概念"}'
```

### 批量上传文档

```bash
curl -X POST "http://localhost:8080/api/rag/upload-documents" \
  -F "files=@doc1.pdf" \
  -F "files=@doc2.txt"
```

### 获取系统状态

```bash
curl "http://localhost:8080/api/rag/status"
```

### 健康检查

```bash
curl "http://localhost:8080/api/rag/health"
```

## 配置说明

主要配置项在 `application.properties` 中：

```properties
# OpenAI配置
spring.ai.openai.api-key=${OPENAI_API_KEY}
spring.ai.openai.chat.options.model=gpt-3.5-turbo

# 数据库配置
spring.datasource.url=jdbc:postgresql://localhost:5432/rag_db

# 文档处理配置
rag.document.chunk-size=1000    # 文档块大小
rag.document.overlap=200        # 块重叠大小
rag.retrieval.top-k=4           # 检索返回的文档数量
rag.retrieval.similarity-threshold=0.7  # 相似度阈值
```

## 项目结构

```
src/
├── main/
│   ├── java/com/example/rag/
│   │   ├── controller/          # REST控制器
│   │   ├── service/             # 核心业务服务
│   │   ├── model/               # 数据模型
│   │   ├── exception/           # 异常处理
│   │   └── RagApplication.java  # 主启动类
│   └── resources/
│       └── application.properties
└── test/
    └── java/com/example/rag/    # 测试代码
```

## 核心组件

### 1. DocumentLoaderService
负责加载和解析各种格式的文档文件。

### 2. TextSplitterService  
提供多种文档分割策略，将大文档切分为适合向量化的块。

### 3. EmbeddingService
集成OpenAI Embeddings API，为文本生成向量表示。

### 4. VectorStoreService
管理向量数据库操作，包括存储、检索和删除文档。

### 5. RagService
核心RAG服务，协调整个问答流程。

## 测试

运行测试：

```bash
mvn test
```

## 部署

### Docker部署

```dockerfile
FROM openjdk:17-jdk-slim
COPY target/spring-ai-rag-1.0.0.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

### Kubernetes部署

提供基本的deployment.yaml配置：

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: spring-ai-rag
spec:
  replicas: 2
  selector:
    matchLabels:
      app: spring-ai-rag
  template:
    metadata:
      labels:
        app: spring-ai-rag
    spec:
      containers:
      - name: spring-ai-rag
        image: spring-ai-rag:latest
        ports:
        - containerPort: 8080
        env:
        - name: OPENAI_API_KEY
          valueFrom:
            secretKeyRef:
              name: openai-secret
              key: api-key
```

## 故障排除

### 常见问题

1. **数据库连接失败**
   - 检查PostgreSQL服务是否运行
   - 验证数据库连接配置
   - 确认PGVector扩展已安装

2. **OpenAI API调用失败**
   - 检查API密钥是否正确配置
   - 确认网络连接正常
   - 查看API调用配额

3. **文档上传失败**
   - 检查文件大小限制
   - 验证文件格式支持
   - 查看磁盘空间

## 贡献指南

欢迎提交Issue和Pull Request来改进项目！谢谢

## 许可证

MIT License
