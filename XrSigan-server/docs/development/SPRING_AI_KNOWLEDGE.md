# AI 知识库管理（分库 / 多格式 / 标签）

> 分支：`feature/spring-ai-spike`  
> 入口：AI 助手 → **知识库**（与对话 / 配置并列）  
> 增强说明：`SPRING_AI_KNOWLEDGE_V2.md`  
> 知识库是 Agent 的**文档记忆**；实时状态查询见 [SPRING_AI_AGENT.md](SPRING_AI_AGENT.md)

## 目标

1. **分库**：多个知识库（library），目录与上传文件归属某一库  
2. **多格式**：`.md` `.txt` `.pdf` `.doc` `.docx` `.xls` `.xlsx`（Tika 抽文本）  
3. **网页抓取**：独立 Tab；公开 URL → 正文/摘要入库，列表分页管理  
4. **标签**：上传/抓取可打标签；对话可按库 + 标签过滤检索  
5. **按库重建**：每库一个向量分片；可重建当前库或全部  
6. **可选自动重建**：小库变更可后台异步重建（`app.ai.rag.auto-reindex`）

## 数据源（重建时合并）

```text
classpath:ai-knowledge/**/*.md     （只读，打入默认库；含 SCHEMA.md 数据字典）
+ 各库 extraDirs（库表 JSON，默认库启动时从 YAML/旧 ai.rag.sources 迁入）
+ 已上传文件（upload-dir + ai_knowledge_files，带 libraryId/tags）
  → 切块 → 分批 Embedding → 每库 SimpleVectorStore 分片（AiLibraryVectorStore 聚合检索）
```

默认库还会索引 `docs/db/SCHEMA.md`。`.sql` 不会入库。

## 存储

| 内容 | 位置 |
|------|------|
| 知识库 | 表 `ai_knowledge_libraries`（含 `extra_dirs` JSON） |
| 上传文件 | 磁盘：`app.ai.rag.upload-dir`；元数据：`ai_knowledge_files`（library_id / file_ext / tags / **source_url**） |
| 向量分片 | `~/.xrsigan/ai-vector-stores/{libraryId}.json`（`store-path` 同级目录） |
| 旧单一文件 | `app.ai.rag.store-path`（仅启动兼容；全量重建后归档 `.bak`） |

## API（权限 `ai.chat`）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/knowledge/status` | 索引状态（含 `autoReindexMode` / `indexingLibraryId` / `indexingChunkDone` / `indexingChunkTotal` / `lastError`） |
| POST | `/knowledge/reindex?libraryId=` | 重建；`libraryId` 空=全部，有值=当前库。失败时返回具体原因（超时、第几批 Embedding 失败） |
| CRUD | `/knowledge/libraries` | 知识库 |
| GET/PUT | `/knowledge/libraries/{id}/dirs` | 库内目录 |
| GET/PUT | `/knowledge/dirs` | 兼容：默认库目录 |
| GET | `/knowledge/files?libraryId=&tag=&origin=` | `origin=upload\|url\|all` |
| POST | `/knowledge/files?libraryId=&tags=` | 多格式上传（可 `reindexStarted`） |
| POST | `/knowledge/files/from-url` | 抓取公开网页 → `.md`（SPA 回退 title/meta/JSON-LD） |
| DELETE | `/knowledge/files/{id}` | 删库+删文件 |

对话请求可选 `libraryId`、`tags[]`（advisor 过滤；分片路由 + metadata 双保险）。

## 自动重建

```yaml
app.ai.rag:
  auto-reindex: async          # async | prompt | off
  auto-reindex-max-bytes: 2097152
  auto-reindex-max-library-files: 30
```

- **async**：上传/抓取/删除且库规模在阈值内 → 后台按库重建，响应 `reindexStarted=true`
- **prompt**：仅提示手动（目录变更默认也偏手动确认）
- **off**：不自动、不强制提示

## 重建超时与分批

```yaml
app.ai.rag:
  embed-timeout-ms: 180000   # Embedding HTTP 超时；对话仍为 60s
  embed-batch-size: 24       # 每批写入切块数
```

重建对切块分批调用 `vectorStore.add`；单批失败会重试一次，仍失败则中止并写入 `lastError`。管理端重建请求超时 10 分钟，重建过程中可轮询 `indexingChunkDone/Total`。

## 约束

- 上传默认上限 10MB；相对路径限制在工作目录下  
- 多实例仍为本机磁盘向量文件（与现 RAG 一致）  
- `.sql` 不索引；表结构请维护 `docs/db/SCHEMA.md` 与 classpath `ai-knowledge/SCHEMA.md`
