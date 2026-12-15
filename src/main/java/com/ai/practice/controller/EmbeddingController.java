package com.ai.practice.controller;

import com.ai.practice.Service.EmbeddingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class EmbeddingController {

    @Autowired
    private EmbeddingService embeddingService;

    @GetMapping("/embeddings")
    public ResponseEntity<float[]> getEmbedding(@RequestParam String text){

        return ResponseEntity.ok(embeddingService.createVector(text));
    }
}
