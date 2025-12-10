package com.berloga.api;

import com.berloga.model.WorkflowEvent;
import com.berloga.model.WorkflowEventFactory;
import com.berloga.model.WorkflowEventFactory.RunContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.berloga.state.StateManager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Logic for fetching and parsing GitHub workflow events.
 */
public class GitHubWorkflowApi {
	private final GitHubApiClient apiClient;
	private final StateManager stateManager;

	public GitHubWorkflowApi(GitHubApiClient apiClient, StateManager stateManager) {
		this.apiClient = apiClient;
		this.stateManager = stateManager;
	}

	/**
	 * Fetches new workflow events since the given timestamp.
	 * 
	 * @param repo				Repository name
	 * @param sinceTimestamp	Events after this time
	 * 
	 * @return Events sorted by timestamp (oldest first)
	 */
	public List<WorkflowEvent> fetchNewEvents(String repo, String sinceTimestamp)
			throws IOException, InterruptedException {
		JsonNode response = apiClient.get("/repos/" + repo + "/actions/runs?per_page=20");
		JsonNode runs = response.get("workflow_runs");
		if (runs == null || !runs.isArray()) {
			return List.of();
		}
		List<WorkflowEvent> allEvents = new ArrayList<>();

		for (JsonNode run : runs) {
			long runId = run.get("id").asLong();
			if (stateManager.isRunProcessed(repo, runId)) {
				continue;
			}
			String updatedAt = run.get("updated_at").asText();
			if (sinceTimestamp != null && updatedAt.compareTo(sinceTimestamp) < 0) {
				continue;
			}
			allEvents.addAll(collectRunEvents(repo, run, sinceTimestamp));
			stateManager.markRunProcessed(repo, runId);
		}
		allEvents.sort(Comparator.comparing(WorkflowEvent::timestamp));
		return allEvents;
	}

	/**
	 * Collects all events for a single workflow run.
	 * 
	 * @param repo				Repository name
	 * @param run				Workflow run data
	 * @param sinceTimestamp	Time threshold
	 * 
	 * @return Events for this run
	 */
	private List<WorkflowEvent> collectRunEvents(String repo, JsonNode run,
			String sinceTimestamp) throws IOException, InterruptedException {
		List<WorkflowEvent> events = new ArrayList<>();
		String createdAt = run.get("created_at").asText();
		if (shouldIncludeEvent(createdAt, sinceTimestamp)) {
			events.add(WorkflowEventFactory.queued(repo, run));
		}
		RunContext runCtx = new RunContext(repo, run);
		JsonNode jobsResponse = apiClient.get("/repos/" + repo + "/actions/runs/" + runCtx.runId + "/jobs");
		JsonNode jobs = jobsResponse.get("jobs");

		if (jobs != null && jobs.isArray()) {
			for (JsonNode job : jobs) {
				events.addAll(collectJobEvents(runCtx, job, sinceTimestamp));
			}
		}
		return events;
	}

	/**
	 * Collects all events for a single job.
	 * 
	 * @param runCtx			Run context
	 * @param job				Job data
	 * @param sinceTimestamp	Time threshold
	 * 
	 * @return Events for this job
	 */
	private List<WorkflowEvent> collectJobEvents(RunContext runCtx, JsonNode job,
			String sinceTimestamp) {
		List<WorkflowEvent> events = new ArrayList<>();
		String startedAt = getTextOrNull(job, "started_at");
		if (startedAt != null && shouldIncludeEvent(startedAt, sinceTimestamp)) {
			events.add(WorkflowEventFactory.jobStarted(runCtx, job));
		}
		JsonNode steps = job.get("steps");
		if (steps != null && steps.isArray()) {
			int stepNumber = 0;
			for (JsonNode step : steps) {
				stepNumber++;
				events.addAll(collectStepEvents(runCtx, job, step, stepNumber,
						sinceTimestamp));
			}
		}
		String jobStatus = job.get("status").asText();
		if ("completed".equals(jobStatus)) {
			String completedAt = getTextOrNull(job, "completed_at");
			if (completedAt != null && shouldIncludeEvent(completedAt, sinceTimestamp)) {
				events.add(WorkflowEventFactory.jobFinished(runCtx, job));
			}
		}
		return events;
	}

	/**
	 * Collects events for a single step.
	 * 
	 * @param runCtx			Run context
	 * @param job				Parent job data
	 * @param step				Step data
	 * @param stepNumber		Step number
	 * @param sinceTimestamp	Time threshold
	 * 
	 * @return Events for this step
	 */
	private List<WorkflowEvent> collectStepEvents(RunContext runCtx, JsonNode job,
			JsonNode step, int stepNumber,
			String sinceTimestamp) {
		List<WorkflowEvent> events = new ArrayList<>();
		String startedAt = getTextOrNull(step, "started_at");
		if (startedAt != null && shouldIncludeEvent(startedAt, sinceTimestamp)) {
			events.add(WorkflowEventFactory.stepStarted(runCtx, job, step, stepNumber));
		}
		String stepStatus = step.get("status").asText();
		if ("completed".equals(stepStatus)) {
			String completedAt = getTextOrNull(step, "completed_at");
			if (completedAt != null && shouldIncludeEvent(completedAt, sinceTimestamp)) {
				events.add(WorkflowEventFactory.stepFinished(runCtx, job, step, stepNumber));
			}
		}
		return events;
	}

	/**
	 * Determines whether an event should be included.
	 * 
	 * @param eventTimestamp	Event time
	 * @param sinceTimestamp	Threshold time
	 * 
	 * @return true if event should be included
	 */
	private boolean shouldIncludeEvent(String eventTimestamp, String sinceTimestamp) {
		return sinceTimestamp != null && eventTimestamp.compareTo(sinceTimestamp) > 0;
	}

	/**
	 * Safely extracts text value from JSON field.
	 * 
	 * @param parent		Parent JSON object
	 * @param fieldName		Field name
	 * 
	 * @return Field value or null
	 */
	private String getTextOrNull(JsonNode parent, String fieldName) {
		JsonNode node = parent.get(fieldName);
		return (node == null || node.isNull()) ? null : node.asText();
	}
}