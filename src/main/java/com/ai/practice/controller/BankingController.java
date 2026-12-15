package com.ai.practice.controller;

import com.ai.practice.Service.BankingService;
import com.ai.practice.model.Customer;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class BankingController {

    private final BankingService bankingService;
    private final ChatClient chatClient;

    public BankingController(BankingService bankingService, OllamaChatModel chatModel) {
        this.bankingService = bankingService;
        this.chatClient= ChatClient.create(chatModel);
    }

    @GetMapping("ollama/{prompt}")
    public ResponseEntity<Customer> getBalance(@PathVariable String prompt) {

        String rawResponse = chatClient.prompt()
                .system("""
                You are a banking assistant.
                Whenever user asks for balance,
                always use the getBalance tool and if they ask profile use the getCustomerProfile.
                """)
                .user(prompt)
                .tools(bankingService)
                .call()
                .content();

             Customer customer=   chatClient.prompt().user(rawResponse)
                        .call()
                        .entity(Customer.class);

        return ResponseEntity.ok(customer);
    }
}