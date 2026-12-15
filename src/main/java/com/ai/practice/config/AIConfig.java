//package com.ai.practice.config;
//
//import org.springframework.ai.ollama.OllamaChatModel;
//import org.springframework.ai.ollama.api.OllamaApi;
//import org.springframework.ai.ollama.api.OllamaChatOptions;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.context.annotation.Primary;
//
//@Configuration
//public class AIConfig {
//
//    @Bean
//    public OllamaApi ollamaApi() {
//        return OllamaApi.builder()
//                .baseUrl("http://localhost:11434")
//                .build();
//    }
//
//    @Bean("llamaModel")
//    public OllamaChatModel llamaModel(OllamaApi ollamaApi) {
//
//        return OllamaChatModel.builder()
//                .ollamaApi(ollamaApi)
//                .ollamaApi(ollamaApi).options(OllamaChatOptions.builder().model("llama3").build())
//                .build();
//    }
//
//    @Bean("deepSeekModel")
//    @Primary
//    public OllamaChatModel deepSeekModel(OllamaApi ollamaApi) {
//
//        return OllamaChatModel.builder()
//                .ollamaApi(ollamaApi).options(OllamaChatOptions.builder().model("deepseek-r1:latest").build())
//                .build();
//    }
//
//    @Bean("qwenModel")
//    public OllamaChatModel qwenModel(OllamaApi ollamaApi) {
//
//        return OllamaChatModel.builder()
//                .ollamaApi(ollamaApi).options(OllamaChatOptions.builder().model("qwen3:latest").build())
//                .build();
//    }
//
//
//}