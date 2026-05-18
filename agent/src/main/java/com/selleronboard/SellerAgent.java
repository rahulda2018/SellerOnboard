package com.selleronboard;

import java.util.Scanner;

public class SellerAgent {

    public static void main(String[] args) {
        String apiKey = System.getenv("ANTHROPIC_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            System.err.println("Error: ANTHROPIC_API_KEY environment variable is not set.");
            System.exit(1);
        }

        String backendUrl = System.getenv().getOrDefault("BACKEND_URL", "http://localhost:4000");

        Scanner scanner = new Scanner(System.in);
        AgentService agentService = new AgentService(apiKey, backendUrl, scanner);

        System.out.println("=================================================");
        System.out.println("  Seller Onboarding Agent");
        System.out.println("=================================================");
        System.out.println("Type your responses below. Press Ctrl+C to exit.");
        System.out.println();

        agentService.run();
        scanner.close();
    }
}
