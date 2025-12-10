package com.berloga.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * HTTP client for GitHub REST API.
 */
public class GitHubApiClient {
	private static final String BASE_URL = "https://api.github.com";

	private final HttpClient client;
	private final ObjectMapper mapper;
	private final String token;

	public GitHubApiClient(String token) {
		this.client = HttpClient.newHttpClient();
		this.mapper = new ObjectMapper();
		this.token = token;
	}

	/**
	 * Sends authenticated GET request to GitHub API.
	 * 
	 * @param path API endpoint path
	 * 
	 * @return Parsed JSON response
	 */
	public JsonNode get(String path) throws IOException, InterruptedException {
		String url = BASE_URL + path;
		HttpResponse<String> response = sendRequest(url);
		if (response.statusCode() != 200) {
			throw new IOException("GitHub API error: " + response.statusCode() + " for " + path);
		}
		checkRateLimit(response);
		return mapper.readTree(response.body());
	}

	/**
	 * Sends HTTP GET request with authentication headers.
	 * 
	 * @param url Full URL to request
	 * 
	 * @return HTTP response with body as string
	 */
	private HttpResponse<String> sendRequest(String url) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(url))
				.header("Authorization", "token " + token)
				.header("Accept", "application/vnd.github+json")
				.GET()
				.build();
		return client.send(request, HttpResponse.BodyHandlers.ofString());
	}

	/**
	 * Checks GitHub rate limit and warns if approaching limit.
	 * 
	 * @param response HTTP response containing rate limit headers
	 */
	private void checkRateLimit(HttpResponse<String> response) {
		String remaining = response.headers().firstValue("X-RateLimit-Remaining").orElse("unknown");
		if (!remaining.equals("unknown")) {
			int remainingRequests = Integer.parseInt(remaining);
			if (remainingRequests < 100) {
				System.err.println("WARNING: Rate limit low: " + remainingRequests + " requests remaining");
			}
		}
	}
}