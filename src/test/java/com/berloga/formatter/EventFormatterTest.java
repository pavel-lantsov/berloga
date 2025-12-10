package com.berloga.formatter;

import com.berloga.model.WorkflowEvent;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EventFormatterTest {

	@Test
	void queuedEventHasBasicFields() {
		WorkflowEvent event = new WorkflowEvent(
				"2025-12-10T10:00:00Z", "facebook/react", 123L, "main", "abc1234",
				456L, "CI", null, null, null, null,
				"queued", null, null, null);

		String result = EventFormatter.format(event);
		assertTrue(result.contains("TS=2025-12-10T10:00:00Z"));
		assertTrue(result.contains("repo=facebook/react"));
		assertTrue(result.contains("run=123"));
		assertTrue(result.contains("branch=main"));
		assertTrue(result.contains("sha=abc1234"));
		assertTrue(result.contains("workflow=CI[456]"));
		assertTrue(result.contains("event=queued"));
		assertFalse(result.contains("job="));
		assertFalse(result.contains("step="));
	}

	@Test
	void jobFinishedIncludesCompletionDetails() {
		WorkflowEvent event = new WorkflowEvent(
				"2025-12-10T10:05:00Z", "test/repo", 1L, "main", "abc",
				2L, "CI", 3L, "build", null, null,
				"finished", "2025-12-10T10:00:00Z", "2025-12-10T10:05:00Z", "success");

		String result = EventFormatter.format(event);
		assertTrue(result.contains("job=build[3]"));
		assertTrue(result.contains("started=2025-12-10T10:00:00Z"));
		assertTrue(result.contains("completed=2025-12-10T10:05:00Z"));
		assertTrue(result.contains("status=success"));
		assertFalse(result.contains("step="));
	}

	@Test
	void stepFinishedShowsStepNumber() {
		WorkflowEvent event = new WorkflowEvent(
				"2025-12-10T10:02:00Z", "org/project", 10L, "feature", "xyz",
				20L, "CI", 30L, "test", 5, "Run tests",
				"finished", "2025-12-10T10:01:00Z", "2025-12-10T10:02:00Z", "failure");
		String result = EventFormatter.format(event);
		assertTrue(result.contains("step=Run tests[5]"));
		assertTrue(result.contains("job=test[30]"));
		assertTrue(result.contains("status=failure"));
	}
}