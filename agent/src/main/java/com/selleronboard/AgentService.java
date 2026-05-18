package com.selleronboard;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class AgentService {

    private static final String ANTHROPIC_API_URL = "https://api.anthropic.com/v1/messages";
    private static final String MODEL = "claude-sonnet-4-6";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private static final String SYSTEM_PROMPT =
            "You are a friendly seller onboarding assistant. Your job is to collect the following " +
            "details from the seller in a conversational manner:\n" +
            "1. First Name\n2. Last Name\n3. Email address\n4. Phone number\n5. Business Name\n\n" +
            "Collect the information naturally — you don't need to ask for all fields at once. " +
            "Once you have all five details, confirm them with the seller, then call the " +
            "'submit_seller' tool to submit the application. " +
            "After submission, thank the seller and let them know their application is under review.";

    private final String apiKey;
    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private final SellerApiClient apiClient;
    private final Scanner scanner;
    private final List<ObjectNode> messages = new ArrayList<>();

    public AgentService(String apiKey, String backendUrl, Scanner scanner) {
        this.apiKey = apiKey;
        this.httpClient = HttpClient.newHttpClient();
        this.mapper = new ObjectMapper();
        this.apiClient = new SellerApiClient(backendUrl);
        this.scanner = scanner;
    }

    public void run() {
        // Kick off the conversation with a greeting request
        addUserMessage("Hello, I'd like to register as a seller.");

        boolean running = true;
        while (running) {
            try {
                JsonNode response = callClaude();
                String stopReason = response.path("stop_reason").asText();
                JsonNode contentBlocks = response.path("content");

                // Print any text blocks Claude returned
                for (JsonNode block : contentBlocks) {
                    if ("text".equals(block.path("type").asText())) {
                        System.out.println("\nAssistant: " + block.path("text").asText());
                    }
                }

                if ("tool_use".equals(stopReason)) {
                    // Find the tool_use block
                    for (JsonNode block : contentBlocks) {
                        if ("tool_use".equals(block.path("type").asText())) {
                            String toolName = block.path("name").asText();
                            String toolUseId = block.path("id").asText();
                            JsonNode input = block.path("input");

                            // Add Claude's response (with tool_use) to history
                            addAssistantContentBlocks(contentBlocks);

                            if ("submit_seller".equals(toolName)) {
                                String result = handleSubmitSeller(input);
                                // Add tool result to history
                                addToolResult(toolUseId, result);
                                // Let Claude finalize the conversation
                                continue;
                            }
                        }
                    }
                } else if ("end_turn".equals(stopReason)) {
                    // Add assistant message to history
                    addAssistantContentBlocks(contentBlocks);

                    // Check if this is a natural stopping point (submitted) or needs user input
                    String lastText = getLastTextContent(contentBlocks);
                    if (lastText.toLowerCase().contains("under review") ||
                        lastText.toLowerCase().contains("submitted") ||
                        lastText.toLowerCase().contains("thank you")) {
                        running = false;
                    } else {
                        // Prompt user for next input
                        System.out.print("\nYou: ");
                        String userInput = scanner.nextLine().trim();
                        if (userInput.isBlank()) continue;
                        addUserMessage(userInput);
                    }
                } else {
                    // Unexpected stop reason — prompt user
                    addAssistantContentBlocks(contentBlocks);
                    System.out.print("\nYou: ");
                    String userInput = scanner.nextLine().trim();
                    if (!userInput.isBlank()) {
                        addUserMessage(userInput);
                    } else {
                        running = false;
                    }
                }

            } catch (Exception e) {
                System.err.println("Error communicating with Claude: " + e.getMessage());
                running = false;
            }
        }

        System.out.println("\nThank you for using the Seller Onboarding Agent. Goodbye!");
    }

    private JsonNode callClaude() throws Exception {
        ObjectNode requestBody = mapper.createObjectNode();
        requestBody.put("model", MODEL);
        requestBody.put("max_tokens", 1024);
        requestBody.put("system", SYSTEM_PROMPT);
        requestBody.set("messages", mapper.valueToTree(messages));
        requestBody.set("tools", buildToolDefinitions());

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ANTHROPIC_API_URL))
                .header("Content-Type", "application/json")
                .header("x-api-key", apiKey)
                .header("anthropic-version", ANTHROPIC_VERSION)
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(requestBody)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode json = mapper.readTree(response.body());

        if (response.statusCode() != 200) {
            throw new RuntimeException("Anthropic API error " + response.statusCode() +
                    ": " + json.path("error").path("message").asText(response.body()));
        }
        return json;
    }

    private ArrayNode buildToolDefinitions() {
        ArrayNode tools = mapper.createArrayNode();

        ObjectNode tool = mapper.createObjectNode();
        tool.put("name", "submit_seller");
        tool.put("description", "Submit the collected seller details to the onboarding system.");

        ObjectNode schema = mapper.createObjectNode();
        schema.put("type", "object");

        ObjectNode props = mapper.createObjectNode();
        props.set("firstName",    fieldDef("string", "Seller's first name"));
        props.set("lastName",     fieldDef("string", "Seller's last name"));
        props.set("email",        fieldDef("string", "Seller's email address"));
        props.set("phone",        fieldDef("string", "Seller's phone number"));
        props.set("businessName", fieldDef("string", "Name of the seller's business"));
        schema.set("properties", props);

        ArrayNode required = mapper.createArrayNode();
        required.add("firstName");
        required.add("lastName");
        required.add("email");
        required.add("phone");
        required.add("businessName");
        schema.set("required", required);

        tool.set("input_schema", schema);
        tools.add(tool);
        return tools;
    }

    private ObjectNode fieldDef(String type, String description) {
        ObjectNode node = mapper.createObjectNode();
        node.put("type", type);
        node.put("description", description);
        return node;
    }

    private String handleSubmitSeller(JsonNode input) {
        try {
            String firstName    = input.path("firstName").asText();
            String lastName     = input.path("lastName").asText();
            String email        = input.path("email").asText();
            String phone        = input.path("phone").asText();
            String businessName = input.path("businessName").asText();

            System.out.println("\n[Agent] Submitting seller to backend...");
            String result = apiClient.submitSeller(firstName, lastName, email, phone, businessName);
            if ("SUCCESS".equals(result)) {
                System.out.println("[Agent] Submission successful.");
                return "Seller successfully submitted. Application is now pending review.";
            } else {
                System.out.println("[Agent] Submission failed: " + result);
                return "Submission failed: " + result;
            }
        } catch (Exception e) {
            return "Submission error: " + e.getMessage();
        }
    }

    private void addUserMessage(String text) {
        ObjectNode msg = mapper.createObjectNode();
        msg.put("role", "user");
        msg.put("content", text);
        messages.add(msg);
    }

    private void addAssistantContentBlocks(JsonNode contentBlocks) {
        ObjectNode msg = mapper.createObjectNode();
        msg.put("role", "assistant");
        msg.set("content", contentBlocks);
        messages.add(msg);
    }

    private void addToolResult(String toolUseId, String result) {
        ObjectNode toolResultBlock = mapper.createObjectNode();
        toolResultBlock.put("type", "tool_result");
        toolResultBlock.put("tool_use_id", toolUseId);
        toolResultBlock.put("content", result);

        ArrayNode content = mapper.createArrayNode();
        content.add(toolResultBlock);

        ObjectNode msg = mapper.createObjectNode();
        msg.put("role", "user");
        msg.set("content", content);
        messages.add(msg);
    }

    private String getLastTextContent(JsonNode contentBlocks) {
        String last = "";
        for (JsonNode block : contentBlocks) {
            if ("text".equals(block.path("type").asText())) {
                last = block.path("text").asText();
            }
        }
        return last;
    }
}
