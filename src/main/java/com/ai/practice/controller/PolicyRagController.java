package com.ai.practice.controller;

import com.ai.practice.Service.PolicyIngestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class PolicyRagController {

    @Autowired
    private PolicyIngestionService policyIngestionService;


    @GetMapping("/rag/{prompt}")
    public ResponseEntity<String> askPolicyWithRag(@PathVariable String prompt){

    String response= policyIngestionService.askPolicy(prompt);
    return ResponseEntity.ok(response);
    }

    @GetMapping("/rag/similarityScores/{prompt}")
    public ResponseEntity<String> similarityScores(@PathVariable String prompt){

        String response= policyIngestionService.printSimilarityScores(prompt);
        return ResponseEntity.ok(response);
    }


}
