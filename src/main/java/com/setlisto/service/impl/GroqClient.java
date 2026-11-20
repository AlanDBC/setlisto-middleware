package com.setlisto.service.impl;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class GroqClient {

	private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
	private static final String DEFAULT_MODEL = "openai/gpt-oss-20b";

	private final String apiKey;
	private final String model;
	private final HttpClient httpClient;
	private final Gson gson;

	public GroqClient(String apiKey) {
		this(apiKey, DEFAULT_MODEL);
	}

	public GroqClient(String apiKey, String model) {
		if (apiKey == null || apiKey.isBlank()) {
			throw new IllegalArgumentException("La API key de Groq no puede estar vacía.");
		}
		this.apiKey = apiKey;
		this.model = (model == null || model.isBlank()) ? DEFAULT_MODEL : model;
		this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
		this.gson = new Gson();
	}

	public String chat(String userPrompt) throws IOException, InterruptedException {
		return chat(null, userPrompt);
	}

	public String chat(String systemPrompt, String userPrompt) throws IOException, InterruptedException {
		String requestBody = buildRequestJson(systemPrompt, userPrompt);

		HttpRequest request = HttpRequest.newBuilder().uri(URI.create(API_URL)).timeout(Duration.ofSeconds(60))
				.header("Authorization", "Bearer " + apiKey).header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8)).build();

		HttpResponse<String> response = httpClient.send(request,
				HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

		if (response.statusCode() < 200 || response.statusCode() >= 300) {
			throw new IOException("Error HTTP " + response.statusCode() + ": " + extractErrorMessage(response.body()));
		}

		return extractAssistantText(response.body());
	}

	private String buildRequestJson(String systemPrompt, String userPrompt) {
		JsonObject root = new JsonObject();
		root.addProperty("model", model);

		JsonArray messages = new JsonArray();

		if (systemPrompt != null && !systemPrompt.isBlank()) {
			JsonObject sysMsg = new JsonObject();
			sysMsg.addProperty("role", "system");
			sysMsg.addProperty("content", systemPrompt);
			messages.add(sysMsg);
		}

		JsonObject userMsg = new JsonObject();
		userMsg.addProperty("role", "user");
		userMsg.addProperty("content", userPrompt);
		messages.add(userMsg);

		root.add("messages", messages);
		return gson.toJson(root);
	}

	private String extractAssistantText(String jsonResponse) throws IOException {
		JsonObject root = JsonParser.parseString(jsonResponse).getAsJsonObject();
		JsonArray choices = root.getAsJsonArray("choices");

		if (choices == null || choices.isEmpty()) {
			throw new IOException("La respuesta de Groq no contiene 'choices': " + jsonResponse);
		}

		JsonObject firstChoice = choices.get(0).getAsJsonObject();
		JsonObject message = firstChoice.getAsJsonObject("message");
		
		if (message == null || !message.has("content")) {
			throw new IOException("Formato de mensaje inesperado en la respuesta: " + jsonResponse);
		}

		return message.get("content").getAsString();
	}

	private String extractErrorMessage(String errorBody) {
		try {
			JsonObject root = JsonParser.parseString(errorBody).getAsJsonObject();
			if (root.has("error") && root.get("error").isJsonObject()) {
				JsonObject error = root.getAsJsonObject("error");
				if (error.has("message")) {
					return error.get("message").getAsString();
				}
			}
		} catch (Exception ignored) {
			// Si el cuerpo no es JSON válido, devuelve el texto crudo
		}
		return errorBody;
	}
	
	public List<String> listModels() throws IOException, InterruptedException {
	    HttpRequest request = HttpRequest.newBuilder()
	            .uri(URI.create("https://api.groq.com/openai/v1/models"))
	            .timeout(Duration.ofSeconds(30))
	            .header("Authorization", "Bearer " + apiKey)
	            .GET()
	            .build();

	    HttpResponse<String> response = httpClient.send(
	            request,
	            HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
	    );

	    if (response.statusCode() < 200 || response.statusCode() >= 300) {
	        throw new IOException("Error HTTP " + response.statusCode() + ": " + extractErrorMessage(response.body()));
	    }

	    JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
	    JsonArray data = root.getAsJsonArray("data");
	    List<String> models = new ArrayList<>();

	    if (data != null) {
	        for (int i = 0; i < data.size(); i++) {
	            JsonObject modelObj = data.get(i).getAsJsonObject();
	            if (modelObj.has("id")) {
	                models.add(modelObj.get("id").getAsString());
	            }
	        }
	    }
	    return models;
	}
}