package com.mall.agent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MallAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(MallAgentApplication.class, args);
        System.out.println("=============================================");
        System.out.println("✅ Mall Agent AI Subsystem Started Successfully!");
        System.out.println("=============================================");
    }

}
