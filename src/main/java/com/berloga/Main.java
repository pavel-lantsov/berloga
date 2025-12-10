package com.berloga;

import com.berloga.api.GitHubApiClient;
import com.berloga.api.GitHubWorkflowApi;
import com.berloga.formatter.EventFormatter;
import com.berloga.model.WorkflowEvent;
import com.berloga.state.StateManager;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class Main {

	private static final int POLL_INTERVAL_SECONDS = 10;
	private static final AtomicBoolean running = new AtomicBoolean(true);

	/**
	 * Application entry point.
	 *
	 * @param args Command line arguments: [0] = repo (owner/name), [1] = GitHub token.
	 */
	public static void main(String[] args) {
		if (args.length < 2) {
			System.out.println("Usage: java -jar berloga.jar <repo> <github_token>");
			return;
		}
		String repo = args[0];
		String token = args[1];
		StateManager stateManager = new StateManager();
		GitHubApiClient apiClient = new GitHubApiClient(token);
		GitHubWorkflowApi workflowApi = new GitHubWorkflowApi(apiClient, stateManager);
		addShutdownHook(stateManager);
		System.out.println("Monitoring workflow runs for repo: " + repo);
		System.out.println("Press Ctrl+C to stop...\n");
		String lastTimestamp = stateManager.getLastTimestamp(repo);
		if (lastTimestamp == null) {
			lastTimestamp = java.time.Instant.now().toString();
			stateManager.updateLastTimestamp(repo, lastTimestamp);
			System.out.println("First run: will only report new events after " + lastTimestamp + "\n");
		} else {
			System.out.println("Resuming from last timestamp: " + lastTimestamp + "\n");
		}
		runPollingLoop(repo, workflowApi, stateManager, lastTimestamp);
	}

	/**
	 * Saves state when Ctrl+C is pressed.
	 *
	 * @param stateManager State manager to save on shutdown
	 */
	private static void addShutdownHook(StateManager stateManager) {
		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			System.out.println("\nGracefully shutting down...");
			running.set(false);
			stateManager.saveState();
		}));
	}

	/**
	 * Main loop: fetch events, print them, update timestamp, sleep, repeat.
	 *
	 * @param repo          Repository name in format "owner/name"
	 * @param workflowApi   API client for fetching workflow events
	 * @param stateManager  State manager for persisting timestamps
	 * @param lastTimestamp Starting timestamp
	 */
	private static void runPollingLoop(String repo, GitHubWorkflowApi workflowApi,
									   StateManager stateManager, String lastTimestamp) {
		while (running.get()) {
			try {
				List<WorkflowEvent> events = workflowApi.fetchNewEvents(repo, lastTimestamp);
				for (WorkflowEvent event : events) {
					System.out.println(EventFormatter.format(event));
					if (event.timestamp().compareTo(lastTimestamp) > 0) {
						lastTimestamp = event.timestamp();
						stateManager.updateLastTimestamp(repo, lastTimestamp);
					}
				}
				Thread.sleep(POLL_INTERVAL_SECONDS * 1000);
			} catch (IOException e) {
				if (running.get())
					System.err.println("Network error: " + e.getMessage());
				break;
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				break;
			}
		}
	}
}