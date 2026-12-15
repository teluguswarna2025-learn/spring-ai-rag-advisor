# spring-ai-rag-advisor
will have Rag related with all the features like topk, similarserach, questionAnsweradvisor etc for practicing
 Day3


## Embedding Fundamentals & Model Landscape

### Why Vectors Instead of One Number Per Word?
- Assigning a single number to every word fails across multiple languages and words with multiple meanings.
- An **embedding** represents text as a dense list of numbers (a vector—e.g., 384, 768, 1024, 1536, or 3072 dimensions) capturing semantic context.
- Texts with similar meaning produce similar vector patterns (for example, `"leave"` and `"vacation"` sit close together in vector space, whereas `"banana"` sits far away).

### Cloud / Provider Embedding Models
- **OpenAI:** Provides native text embedding models with **1536 dimensions** (`text-embedding-3-small`) and **3072 dimensions** (`text-embedding-3-large`).
- **Anthropic:** Does not provide its own first-party embedding model; typically paired with third-party embedding providers such as **Voyage AI**.
- **Mistral:** Offers dedicated models for text (`mistral-embed`) and code (`codestral-embed`).
- **General Dimension Benchmarks:** Text embedding models commonly default to **1024 dimensions** (or 768/1536), while code embedding models commonly default to **1536 dimensions** (up to **3072 dimensions** max).

### Free Local Embedding Models in Ollama
| Model Name | Vector Size (Dimensions) | Best For | Pull Command |
| :--- | :---: | :--- | :--- |
| **`nomic-embed-text`** | **768** | Fast, lightweight, great for local practice & long context | `ollama pull nomic-embed-text` |
| **`mxbai-embed-large`** | **1024** | Higher retrieval accuracy for English docs & policies | `ollama pull mxbai-embed-large` |
| **`all-minilm`** | **384** | Ultra-fast & tiny (~45 MB), ideal when RAM/CPU is tight | `ollama pull all-minilm` |
| **`bge-m3`** | **1024** | Multilingual documents & mixed-language search | `ollama pull bge-m3` |

### How `SimpleVectorStore` Uses JVM Heap Memory (RAM)
- **In-memory storage:** `SimpleVectorStore` acts like an in-memory `ConcurrentHashMap` / `List` inside your Spring Boot JVM process—keeping text chunks, metadata maps, and `float[]` embedding arrays on the heap (all data resets when the application stops).
- **Memory math per vector:** Each Java `float` takes **4 bytes**. With `nomic-embed-text` (**768 dimensions**), one raw vector uses `768 × 4 = 3,072 bytes (~3 KB)` plus Java object, chunk text, and metadata overhead.
- **When to switch to `PgVectorStore` (Day 4):** `SimpleVectorStore` is ideal for zero-setup local practice. When ingesting large PDFs or thousands of chunks where JVM heap usage risks `OutOfMemoryError`, move to PostgreSQL + **pgvector** (`PgVectorStore`) for disk-backed persistence.

---

## Core Concepts Covered

### 1. Multi-Document Ingestion (`ResourcePatternResolver`)
Instead of loading a single hardcoded file, `PolicyIngestionService` scans `classpath*:policies/*.txt` at startup (`@PostConstruct`) so every policy file is automatically read, chunked with `TokenTextSplitter`, and stored in `VectorStore`.

### 2. Dynamic Metadata Tagging
Before splitting documents into chunks, metadata is extracted from each filename (e.g., `hr-vacation-policy.txt` → `department="hr"`, `policyType="vacation"`):
- `file.getMetadata().putIfAbsent("department", fileName[0]);`
- `file.getMetadata().putIfAbsent("policyType", fileName[1]);`
- Because metadata is attached **before** `splitter.apply(docs)`, every chunk generated from a file inherits its parent document's metadata.

### 3. Metadata Pre-Filtering (`filterExpression`)
Inside `QuestionAnswerAdvisor`, `SearchRequest` uses `.filterExpression("policyType == 'vacation'")`:
- **How it works:** Metadata filtering runs **before** vector similarity ranking (acting like a gatekeeper). Only chunks matching `policyType == 'vacation'` are evaluated for semantic similarity; chunks from other policy types are excluded regardless of text overlap.
- **Key & value sensitivity:** Metadata field names and string values are case- and spelling-sensitive (`policyType`, not `polictype`).

### 4. Embedding Similarity & `similarityThreshold`
- **How embeddings work:** `nomic-embed-text` converts text into dense numerical vectors representing semantic meaning rather than exact keywords. Related concepts (e.g., `"leave"` and `"vacation"`) sit close together in vector space, whereas unrelated words (e.g., `"banana"`) sit far apart.
- **`similarityThreshold(0.6)`:** Instructs `VectorStore` to return only chunks whose similarity score (`0.0` to `1.0`) is `>= 0.6`, filtering out weak or unrelated matches.
- **Inspecting scores without manual math:** `Document#getScore()` exposes the similarity score directly from `vectorStore.similaritySearch(...)`.

### 5. Grounded System Prompting & Endpoint Design
- **`.system(...)` instructions:** Adding explicit system instructions ensures `qwen3` answers strictly from the injected context, summarizes matching rules even when given short topic phrases (such as `"policy of vacation"`), and responds with `"Not found in policy."` when context is missing.
- **URL parameter tip:** Prefer `@RequestParam` (`/api/rag?prompt=...`) over `@PathVariable` (`/api/rag/{prompt}`) so spaces and `?` characters in natural-language questions are not truncated by URL query parsing.

---

## Troubleshooting Lessons Learned

| Symptom | Root Cause | Fix |
| :--- | :--- | :--- |
| `HTTP 404 - model 'mxbai-embed-large' not found` despite setting `nomic-embed-text` | Stale compiled classes in `target/classes` or active profile/config mismatch | Run a clean Maven build (`mvn clean compile` / IntelliJ **Rebuild Project**) and verify `spring.ai.ollama.embedding.model=nomic-embed-text`. |
| LLM asks *"Please specify the question you'd like to ask about the vacation policy"* | `QuestionAnswerAdvisor` injected the vacation context, but the input was a short phrase (`"policy of vacation"`) without a `.system(...)` rule on how to handle topic phrases | Add a `.system(...)` prompt instructing the assistant to summarize matching rules for short topic phrases and answer strictly from context. |
| Empty results when testing `filterExpression` | Either the target text lives under a different `policyType` tag or scores slightly below `similarityThreshold(0.6)` | Verify metadata tags on ingested chunks and test `similaritySearch` with a lower threshold (e.g., `0.3`–`0.4`) to inspect `doc.getScore()`. |

---

## Key Service Implementation (`PolicyIngestionService.java`)

```java
@Service
public class PolicyIngestionService {

    private final VectorStore vectorStore;
    private final ChatClient chatClient;
    private final ResourcePatternResolver resourcePatternResolver;
    private final TokenTextSplitter splitter = new TokenTextSplitter();

    public PolicyIngestionService(
            VectorStore vectorStore,
            OllamaChatModel chatModel,
            ResourcePatternResolver resourcePatternResolver) {
        this.vectorStore = vectorStore;
        this.chatClient = ChatClient.create(chatModel);
        this.resourcePatternResolver = resourcePatternResolver;
    }

    @PostConstruct
    public void init() throws IOException {
        int count = loadSamplePolicies();
        System.out.println("POST_CONSTRUCT INGESTED CHUNKS: " + count);
    }

    public int loadSamplePolicies() throws IOException {
        List<Document> docs = new ArrayList<>();
        Resource[] resources = resourcePatternResolver.getResources("classpath*:policies/*.txt");

        for (var resource : resources) {
            String rawName = resource.getFilename() != null ? resource.getFilename() : "general-general-policy.txt";
            String[] fileName = rawName.split("-");
            TextReader reader = new TextReader(resource);
            List<Document> fileDocuments = reader.get();

            for (var file : fileDocuments) {
                file.getMetadata().putIfAbsent("department", fileName[0]);
                file.getMetadata().putIfAbsent("policyType", fileName[1]);
            }
            docs.addAll(fileDocuments);
        }

        List<Document> chunks = splitter.apply(docs);
        vectorStore.add(chunks);
        return chunks.size();
    }

    public String askPolicy(String query) {
        var qaAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder()
                        .similarityThreshold(0.6)
                        .topK(2)
                        .filterExpression("policyType == 'vacation'")
                        .build())
                .build();

        return chatClient.prompt()
                .system(\"\"\"
                        You are a company policy assistant.
                        Answer or summarize the relevant rules using ONLY the provided context.
                        If the user enters a short topic phrase (like "policy of vacation"), summarize the matching policy details from the context.
                        If the answer is not in the context, reply: "Not found in policy."
                        \"\"\")
                .advisors(qaAdvisor)
                .user(query)
                .call()
                .content();
    }

    public void printSimilarityScores(String query) {
        List<Document> matches = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(3)
                        .build());

        for (Document doc : matches) {
            System.out.println("Score: " + doc.getScore()
                    + " | policyType: " + doc.getMetadata().get("policyType")
                    + " | text: " + doc.getText());
        }
    }
}



===============================================================================

# Day 3 – Embeddings, Vector Store, Metadata & RAG

Embeddings

✅ Understood what embeddings are and why they are used.

✅ Generated embeddings using Spring AI's EmbeddingModel.

    float[] vector = embeddingModel.embed(text);

✅ Learned that semantically similar texts produce similar vectors.

Examples:

    leave ≈ vacation
    leave ≠ banana

✅ Understood that embeddings convert text into numerical vectors for semantic similarity comparison.

--------------------------------------------------

Chunking

✅ Used TokenTextSplitter.

    TokenTextSplitter splitter = new TokenTextSplitter();

✅ Split large documents into smaller chunks before vectorization.

✅ Understood why chunking is required:

    Large Document
          ↓
      Small Chunks
          ↓
      Embeddings
          ↓
      Vector Store

✅ Learned the impact of chunk size on retrieval quality.

--------------------------------------------------

Vector Store

✅ Configured and used InMemoryVectorStore.

✅ Stored document chunks in the vector database.

    vectorStore.add(chunks);

✅ Understood that Vector Store saves embeddings and associated metadata for retrieval.

--------------------------------------------------

Retrieval & Similarity Search

✅ Performed semantic search using:

    vectorStore.similaritySearch(...)

✅ Used topK() to control the number of retrieved chunks.

✅ Used similarityThreshold() to filter low-quality matches.

✅ Compared different threshold and topK values to understand retrieval tuning.

✅ Printed and analyzed similarity scores.

    System.out.println(doc.getScore());

✅ Learned how vector search finds semantically relevant content rather than exact keyword matches.

--------------------------------------------------

Metadata

✅ Created metadata for documents.

    file.getMetadata().put("department", "HR");
    file.getMetadata().put("policyType", "leave");

✅ Propagated metadata to chunked documents.

✅ Implemented metadata-based retrieval.

✅ Used metadata filters.

Examples:

    .filterExpression("policyType == 'vacation'")

    .filterExpression("department == 'Finance'")

    .filterExpression(
        "department == 'HR' && policyType == 'leave'"
    )

✅ Understood how enterprise RAG systems combine semantic search and metadata filtering.

--------------------------------------------------

Document Ingestion

✅ Loaded individual documents using Spring AI TextReader.

    TextReader reader = new TextReader(resource);

✅ Implemented multiple document ingestion.

    classpath*:policies/*.txt

✅ Used ResourcePatternResolver for automatic document discovery.

✅ Extracted metadata from file names.

Example:

    HR-leave-policy.txt

Generated metadata:

    department = HR
    policyType = leave

✅ Built automated ingestion workflow.

--------------------------------------------------

RAG (Retrieval Augmented Generation)

Manual RAG

✅ Implemented manual retrieval flow.

    Question
         ↓
    Vector Search
         ↓
    Retrieved Chunks
         ↓
    Build Context
         ↓
    Send To LLM
         ↓
    Answer

✅ Constructed context manually from retrieved documents.

✅ Added custom system instructions.

--------------------------------------------------

Advisor-Based RAG

✅ Implemented QuestionAnswerAdvisor.

    QuestionAnswerAdvisor.builder(vectorStore)

✅ Replaced manual context-building logic with Advisor-based retrieval.

✅ Understood advisor responsibilities:

    Question
         ↓
      Advisor
         ↓
    Vector Search
         ↓
    Context Injection
         ↓
        LLM
         ↓
      Answer

✅ Configured:

    .topK()
    .similarityThreshold()
    .filterExpression()

✅ Compared Manual RAG and Advisor-Based RAG implementations.

--------------------------------------------------

Policy Assistant Project

✅ Built a complete RAG-based policy assistant.

Supported policy categories:

• Leave Policy
• Vacation Policy
• Remote Work Policy
• Expense Policy

✅ Retrieved answers from Vector Store knowledge instead of relying solely on model knowledge.

✅ Tested cross-document retrieval.

✅ Tested metadata-based retrieval.

✅ Validated retrieval quality using similarity scores.

--------------------------------------------------

Key Concepts Learned

✅ Embeddings

✅ Vector Representation

✅ Chunking

✅ Vector Store

✅ Similarity Search

✅ Metadata

✅ Metadata Filtering

✅ Document Ingestion

✅ Manual RAG

✅ Advisor-Based RAG

✅ Multi-Document Retrieval

✅ Retrieval Tuning (topK, similarityThreshold)

✅ Similarity Score Analysis

✅ Policy Assistant Implementation

--------------------------------------------------

Day 3 Status

✅ Embeddings

✅ Chunking

✅ Vector Store

✅ Similarity Search

✅ Metadata

✅ Metadata Filtering

✅ Document Ingestion

✅ Manual RAG

✅ Advisor-Based RAG

✅ Policy Assistant

✅ Day 3 Completed

Next Topic:

➡️ Day 4 – Conversation Memory

Topics:
• Chat Memory
• MessageChatMemoryAdvisor
• ChatMemoryRepository
• Session-Based Conversations
• Memory + RAG Integration