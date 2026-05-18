package com.selleronboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class SellerApiClient {

    private final String backendUrl;
    private final HttpClient httpClient;
    private final ObjectMapper mapper;

    public SellerApiClient(String backendUrl) {
        this.backendUrl = backendUrl;
        this.httpClient = HttpClient.newHttpClient();
        this.mapper = new ObjectMapper();
    }

    public String submitSeller(String firstName, String lastName, String email,
                                String phone, String businessName) throws Exception {
        ObjectNode body = mapper.createObjectNode();
        body.put("firstName", firstName);
        body.put("lastName", lastName);
        body.put("email", email);
        body.put("phone", phone);
        body.put("businessName", businessName);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(backendUrl + "/api/sellers"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() == 201) {
            return "SUCCESS";
        } else {
            return "FAILED: HTTP " + response.statusCode() + " — " + response.body();
        }
    }
}
