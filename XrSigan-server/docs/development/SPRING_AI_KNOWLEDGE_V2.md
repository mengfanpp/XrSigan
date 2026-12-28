# AI 知识库增强：多格式 / 分库 / 标签

> 分支：`feature/spring-ai-spike`

## 目标

1. **多格式上传与目录索引**：`.md` `.txt` `.pdf` `.doc` `.docx` `.xls` `.xlsx`
2. **分库**：多个知识库（library），文件与索引目录归属某一库
3. **标签**：上传时可打标签；对话时可按库 + 标签过滤检索

## 模型

```text
ai_knowledge_libraries
  id, code, name, description, extra_dirs(JSON), status, timestamps

ai_knowledge_files
  + library_id, file_ext, tags (逗号分隔)
```

默认库 `default`：启动时若不存在则创建，并接管原 YAML/`ai.rag.sources` 目录配置。

## 向量与检索

- **按库分片**：`~/.xrsigan/ai-vector-stores/{libraryId}.json`，由 `AiLibraryVectorStore` 聚合检索（对话 `libraryId` 可路由到单库）
- Document metadata：`libraryId`、`tags`（List）、`source`、`fileExt`、`originalName`
- 对话请求可选 `libraryId` + `tags[]` → `AiRagQueryContext` → Retriever `filterExpression`

## 解析

`AiDocumentTextExtractor`：文本类直接读；Office/PDF 走 Apache Tika（+ 现有 POI）。

## API 增量

| 方法 | 路径 | 说明 |
|------|------|------|
| CRUD | `/knowledge/libraries` | 知识库 |
| GET/PUT | `/knowledge/libraries/{id}/dirs` | 库内目录 |
| POST | `/knowledge/files?libraryId=&tags=` | 多格式上传 |
| GET | `/knowledge/files` | 增加 libraryId / tag 筛选 |

对话：`AdminAiChatRequest` 增加 `libraryId`、`tags`。
