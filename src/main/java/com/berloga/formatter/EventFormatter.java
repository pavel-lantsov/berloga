package com.berloga.formatter;

import com.berloga.model.WorkflowEvent;

/**
 * Formats workflow events into structured log lines.
 */
public class EventFormatter {
	/**
	 * Formats a workflow event into a single log line.
	 *
	 * @param event The workflow event to format
	 * 
	 * @return Formatted string with pipe-separated key=value pairs
	 */
	public static String format(WorkflowEvent event) {
		StringBuilder sb = new StringBuilder();
		sb.append("TS=").append(event.timestamp());
		sb.append(" | repo=").append(event.repo());
		sb.append(" | run=").append(event.runId());
		sb.append(" | branch=").append(event.branch());
		sb.append(" | sha=").append(event.sha());
		sb.append(" | workflow=").append(event.workflow())
				.append("[").append(event.workflowId()).append("]");

		if (event.job() != null) {
			sb.append(" | job=").append(event.job())
					.append("[").append(event.jobId()).append("]");
		}
		if (event.step() != null) {
			sb.append(" | step=").append(event.step())
					.append("[").append(event.stepNumber()).append("]");
		}
		sb.append(" | event=").append(event.event());
		if (event.started() != null && !event.event().equals("queued")) {
			sb.append(" | started=").append(event.started());
		}
		if (event.completed() != null) {
			sb.append(" | completed=").append(event.completed());
		}
		if (event.status() != null) {
			sb.append(" | status=").append(event.status());
		}
		return sb.toString();
	}
}