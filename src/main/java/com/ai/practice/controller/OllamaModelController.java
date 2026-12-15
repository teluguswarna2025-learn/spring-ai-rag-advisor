package com.ai.practice.controller;

import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class OllamaModelController {

    private OllamaChatModel chatModel;

    public OllamaModelController(OllamaChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping("/ollama/chatmodel/{prompt}")
    public ResponseEntity<String> getAnswer(@PathVariable String prompt){
        return ResponseEntity.ok(chatModel.call(prompt));
    }

    @GetMapping("/")
    public ResponseEntity<String> getAnswer(){
        return ResponseEntity.ok("Hello Ayaan");
    }
}
