package com.ai.practice.Service;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

@Service
public class BankingService {



    @Tool( name = "getBalance",
            description = "Always use this tool whenever user asks anything about bank balance, account balance or available funds")
    //Spring AI register this method as a tool that an LLM can call
    //Spring AI automatically creates the tool definition.
    public String getBalance(){
        System.out.println("BALANCE TOOL EXECUTED");
        return " i have 5000 INR balance";
    }

    @Tool( name = "getBalanceWithAccountNo",
            description = "Always use this tool whenever user asks anything about bank balance, account balance or available funds using Account Number")
    //Spring AI register this method as a tool that an LLM can call
    //Spring AI automatically creates the tool definition.
    public String getBalanceWithAccNo(String accountNo){
        System.out.println("BALANCE TOOL EXECUTED WITH ACC NO.");
        return " i have "+ accountNo +" 10000 INR balance";
    }


    @Tool( name = "getCustomerProfile",
            description = "Always use this tool whenever user asks anything about profile name")
    //Spring AI register this method as a tool that an LLM can call
    //Spring AI automatically creates the tool definition.
    public String getCustomerProfile(){
        System.out.println("PROFILE TOOL EXECUTED");
        return " my name is swarna";
    }


}
