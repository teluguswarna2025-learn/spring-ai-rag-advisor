package com.ai.practice.Service;

import jakarta.annotation.PostConstruct;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
public class PolicyIngestionService {

    private final VectorStore vectorStore;

    private ChatClient chatClient;

    // TokenTextSplitter splits long text into chunks with overlap so context isn't cut at boundaries.
// Short strings (~15-20 words) already fit in 1 chunk each, so 3 docs = 3 chunks.
    private final TokenTextSplitter splitter = new TokenTextSplitter();

    public PolicyIngestionService(VectorStore vectorStore, OllamaChatModel chatModel) {
        this.vectorStore = vectorStore;
        this.chatClient= ChatClient.create(chatModel);
    }
    // Runs once after bean construction/injection to load policy.txt into VectorStore.
    @PostConstruct
    public void init() throws IOException {
        int count= loadSamplePolicies();
        System.out.println("POST_CONSTRUCT INGESTED CHUNKS: " + count);
    }

    public int loadSamplePolicies() throws IOException {

//        ClassPathResource resources=new ClassPathResource("policy.txt");
//        String content;
//        try(var inputStream= resources.getInputStream()){
//            content=new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
//        }
//        Document docs=new Document(content);
//        List<Document> chunks = splitter.apply(List.of(docs));

        TextReader reader=new TextReader(new ClassPathResource("policy.txt")); // Spring AI text Reader
        List<Document> docs=reader.get();

        List<Document> chunks = splitter.apply(docs);
        vectorStore.add(chunks);
        return chunks.size();
    }

    public List<Document> searchSimilar(String query, int topK) {
        return vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        // topK = max number of closest chunks to return; add .similarityThreshold(0.6) to drop weak matches
                        // and .filterExpression("category == 'leave'") to filter by metadata.
                        .topK(topK)
                        .similarityThreshold(0.6)
                        .build());
    }

    public String askPolicy(String query){

        // BEFORE: Manual wiring in your service
//        List<Document> companyPolicyDoc=searchSimilar(query,2);
//        String context= companyPolicyDoc.stream().map(Document::getText).reduce("",(a,b)-> a+"\n---\n"+ b);
//        String answer= chatClient.prompt()
//                .system("""
//                        You are a company policy assistant.
//                        Answer ONLY using the provided Context.
//                        If the answer is not in the Context, reply: "Not found in policy."
//                        """)
//                .user("context= "+context+"user prompt="+query)
//                .call().content();

        // AFTER: QuestionAnswerAdvisor handles search + context injection automatically
        // topK = max number of closest chunks to return; add .similarityThreshold(0.6) to drop weak matches
        // and .filterExpression("category == 'leave'") to filter by metadata.
        // QuestionAnswerAdvisor acts like a prompt interceptor/filter: it queries VectorStore and
        // injects matching context automatically instead of manually gluing strings in Java.
                var qaAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
                        .searchRequest(SearchRequest.builder()
                                .similarityThreshold(0.6)
                                .topK(2)
                                .build())
                        .build();
               String answer= chatClient.prompt().advisors(qaAdvisor).user(query).call().content();
                return answer;

    }
}
