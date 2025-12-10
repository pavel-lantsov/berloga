package com.berloga.state;

import java.io.*;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Manages persistent state between application runs.
 */
public class StateManager {
	/** File storing last timestamp for each repo */
	private static final String STATE_FILE = ".berloga_state";
	/** File storing processed run IDs for each repo */
	private static final String PROCESSED_FILE = ".berloga_processed";

	private Map<String, String> repoStates = new HashMap<>();
	private Map<String, Set<Long>> processedRuns = new HashMap<>();

	/**
	 * Creates StateManager and loads state from disk.
	 */
	public StateManager() {
		loadState();
		loadProcessedRuns();
	}

	/**
	 * Loads timestamps from .berloga_state file.
 	*/
	private void loadState() {
		File file = new File(STATE_FILE);
		if (file.exists()) {
			try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
				String line;
				while ((line = reader.readLine()) != null) {
					String[] parts = line.split("=", 2);
					if (parts.length == 2) {
						repoStates.put(parts[0], parts[1]);
					}
				}
			} catch (IOException e) {
				System.err.println("Failed to load state: " + e.getMessage());
			}
		}
	}

	/**
	 * Loads processed run IDs from .berloga_processed file.
	 */
	private void loadProcessedRuns() {
		File file = new File(PROCESSED_FILE);
		if (file.exists()) {
			try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
				String line;
				while ((line = reader.readLine()) != null) {
					String[] parts = line.split("=", 2);
					if (parts.length == 2) {
						String repo = parts[0];
						String[] runIds = parts[1].split(",");
						Set<Long> runs = new HashSet<>();
						for (String id : runIds) {
							if (!id.isEmpty()) {
								runs.add(Long.parseLong(id));
							}
						}
						processedRuns.put(repo, runs);
					}
				}
			} catch (IOException e) {
				System.err.println("Failed to load processed runs: " + e.getMessage());
			}
		}
	}

	/**
	 * Saves both timestamp and processed run state to disk.
	 */
	public void saveState() {
		try (BufferedWriter writer = new BufferedWriter(new FileWriter(STATE_FILE))) {
			for (Map.Entry<String, String> entry : repoStates.entrySet()) {
				writer.write(entry.getKey() + "=" + entry.getValue());
				writer.newLine();
			}
		} catch (IOException e) {
			System.err.println("Failed to save state: " + e.getMessage());
		}
		try (BufferedWriter writer = new BufferedWriter(new FileWriter(PROCESSED_FILE))) {
			for (Map.Entry<String, Set<Long>> entry : processedRuns.entrySet()) {
				writer.write(entry.getKey() + "=");
				boolean first = true;
				for (Long runId : entry.getValue()) {
					if (!first)
						writer.write(",");
					writer.write(String.valueOf(runId));
					first = false;
				}
				writer.newLine();
			}
		} catch (IOException e) {
			System.err.println("Failed to save processed runs: " + e.getMessage());
		}
	}

	/**
	 * Gets the last processed timestamp for a repository.
	 * 
	 * @param repo Repository name in format "owner/name"
	 * @return Last timestamp or null if first run
	 */
	public String getLastTimestamp(String repo) {
		return repoStates.get(repo);
	}

	/**
	 * Updates the last processed timestamp for a repository.
	 * 
	 * @param repo      Repository name
	 * @param timestamp New timestamp
	 */
	public void updateLastTimestamp(String repo, String timestamp) {
		repoStates.put(repo, timestamp);
	}

	/**
	 * Checks if a workflow run has already been processed.
	 * 
	 * @param repo  Repository name
	 * @param runId Workflow run ID
	 * @return true if already processed, false otherwise
	 */
	public boolean isRunProcessed(String repo, long runId) {
		Set<Long> runs = processedRuns.get(repo);
		return runs != null && runs.contains(runId);
	}

	/**
	 * Marks a workflow run as processed and trims old entries if needed.
	 * 
	 * @param repo  Repository name
	 * @param runId Workflow run ID to mark as processed
	 */
	public void markRunProcessed(String repo, long runId) {
		processedRuns.computeIfAbsent(repo, k -> new HashSet<>()).add(runId);
		Set<Long> runs = processedRuns.get(repo);
		if (runs.size() > 100) {
			Set<Long> trimmed = runs.stream()
					.sorted(Comparator.reverseOrder())
					.limit(50)
					.collect(Collectors.toSet());
			processedRuns.put(repo, trimmed);
		}
	}
}