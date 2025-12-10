package com.berloga.model;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Factory for creating WorkflowEvent instances from GitHub API JSON responses.
 */
public class WorkflowEventFactory {

	/**
	 * Context data extracted from a workflow run.
	 */
	public static class RunContext {
		public final String repo;
		public final long runId;
		public final String branch;
		public final String sha;
		public final long workflowId;
		public final String workflow;

		/**
		 * Extracts run context from GitHub API response.
		 * 
		 * @param repo Repository name
		 * @param run  JsonNode with workflow run data
		 */
		public RunContext(String repo, JsonNode run) {
			this.repo = repo;
			this.runId = run.get("id").asLong();
			this.branch = run.get("head_branch").asText();
			this.sha = run.get("head_sha").asText().substring(0, 7);
			this.workflowId = run.get("workflow_id").asLong();
			this.workflow = run.get("name").asText();
		}
	}

	/**
	 * Creates a "workflow queued" event.
	 * 
	 * @param repo Repository name
	 * @param run  JsonNode with workflow run data
	 * 
	 * @return WorkflowEvent with event="queued"
	 */
	public static WorkflowEvent queued(String repo, JsonNode run) {
		RunContext ctx = new RunContext(repo, run);
		return new WorkflowEvent(
				run.get("created_at").asText(),
				ctx.repo, ctx.runId, ctx.branch, ctx.sha, ctx.workflowId, ctx.workflow,
				null, null, null, null, "queued", null, null, null);
	}

	/**
	 * Creates a "job started" event.
	 * 
	 * @param ctx Run context (workflow data)
	 * @param job JsonNode with job data
	 * 
	 * @return WorkflowEvent with event="started"
	 */
	public static WorkflowEvent jobStarted(RunContext ctx, JsonNode job) {
		String startedAt = job.get("started_at").asText();
		return new WorkflowEvent(
				startedAt,
				ctx.repo, ctx.runId, ctx.branch, ctx.sha, ctx.workflowId, ctx.workflow,
				job.get("id").asLong(), job.get("name").asText(),
				null, null, "started", startedAt, null, null);
	}

	/**
	 * Creates a "job finished" event.
	 * 
	 * @param ctx Run context
	 * @param job JsonNode with job data
	 * 
	 * @return WorkflowEvent with event="finished"
	 */
	public static WorkflowEvent jobFinished(RunContext ctx, JsonNode job) {
		return new WorkflowEvent(
				job.get("completed_at").asText(),
				ctx.repo, ctx.runId, ctx.branch, ctx.sha, ctx.workflowId, ctx.workflow,
				job.get("id").asLong(), job.get("name").asText(),
				null, null, "finished",
				job.get("started_at").asText(),
				job.get("completed_at").asText(),
				getTextOrNull(job, "conclusion"));
	}

	/**
	 * Creates a "step started" event.
	 * 
	 * @param ctx        Run context
	 * @param job        JsonNode with parent job data
	 * @param step       JsonNode with step data
	 * @param stepNumber Step number (1-indexed)
	 * 
	 * @return WorkflowEvent with event="started"
	 */
	public static WorkflowEvent stepStarted(RunContext ctx, JsonNode job, JsonNode step, int stepNumber) {
		String startedAt = step.get("started_at").asText();
		return new WorkflowEvent(
				startedAt,
				ctx.repo, ctx.runId, ctx.branch, ctx.sha, ctx.workflowId, ctx.workflow,
				job.get("id").asLong(), job.get("name").asText(),
				stepNumber, step.get("name").asText(),
				"started", startedAt, null, null);
	}

	/**
	 * Creates a "step finished" event.
	 * 
	 * @param ctx        Run context
	 * @param job        JsonNode with parent job data
	 * @param step       JsonNode with step data
	 * @param stepNumber Step number
	 * 
	 * @return WorkflowEvent with event="finished"
	 */
	public static WorkflowEvent stepFinished(RunContext ctx, JsonNode job, JsonNode step, int stepNumber) {
		return new WorkflowEvent(
				step.get("completed_at").asText(),
				ctx.repo, ctx.runId, ctx.branch, ctx.sha, ctx.workflowId, ctx.workflow,
				job.get("id").asLong(), job.get("name").asText(),
				stepNumber, step.get("name").asText(),
				"finished",
				step.get("started_at").asText(),
				step.get("completed_at").asText(),
				getTextOrNull(step, "conclusion"));
	}

	/**
	 * Safely extracts text from JSON, returning null instead of "null" string.
	 * 
	 * @param node  JSON object
	 * @param field Field name
	 * 
	 * @return Field value or null
	 */
	private static String getTextOrNull(JsonNode node, String field) {
		JsonNode value = node.get(field);
		return (value == null || value.isNull()) ? null : value.asText();
	}
}