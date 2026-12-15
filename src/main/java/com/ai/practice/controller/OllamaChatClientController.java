package com.ai.practice.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class OllamaChatClientController {

    private ChatClient chatClient;

    public OllamaChatClientController(OllamaChatModel chatModel) {
        this.chatClient = ChatClient.create(chatModel);
    }

    @GetMapping("/ollama/chatclient/{prompt}")
    public ResponseEntity<String> getAnswer(@PathVariable String prompt){


//       String response=  chatClient.prompt(prompt)
//                .call()
//                .chatResponse()   // Returns ChatResponse object
//                .getResult()      // Returns ChatResult
//                .getOutput()      // Returns ChatOutput
//                .getText();       // Final text content

//        String response2=chatClient.prompt(prompt).call().content();
//        String response3= chatClient.prompt().call().chatResponse().getResult().getOutput().getText();
        String response4= chatClient.prompt()
                .system("I am Java backend developer learning AI give answer in 5 lines with more fast")
                .user(prompt).call().content();
        return ResponseEntity.ok(response4);
    }

}
