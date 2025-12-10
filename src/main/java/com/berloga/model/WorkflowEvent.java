package com.berloga.model;

/**
 * Immutable value object representing a GitHub Actions workflow event.
 */
public record WorkflowEvent(
		String timestamp,
		String repo,
		long runId,
		String branch,
		String sha,
		long workflowId,
		String workflow,
		Long jobId,
		String job,
		Integer stepNumber,
		String step,
		String event,
		String started,
		String completed,
		String status) {
}