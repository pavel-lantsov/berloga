package com.berloga.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WorkflowEventTest {
	
	private WorkflowEvent makeQueued(String ts, String repo, long runId) {
		return new WorkflowEvent(
				ts, repo, runId, "main", "abc1234",
				456L, "CI", null, null, null, null,
				"queued", null, null, null);
	}

	private WorkflowEvent makeJobStarted(String ts, String repo, long runId, long jobId, String jobName) {
		return new WorkflowEvent(
				ts, repo, runId, "main", "abc",
				2L, "CI", jobId, jobName, null, null,
				"started", ts, null, null);
	}

	private WorkflowEvent makeStepFinished(String ts, String repo, long runId, int stepNum, String stepName,
			String status) {
		return new WorkflowEvent(
				ts, repo, runId, "main", "abc",
				2L, "CI", 3L, "test", stepNum, stepName,
				"finished", "2025-12-10T09:59:00Z", ts, status);
	}

	@Test
	void queuedEventHasNoJobOrStep() {
		WorkflowEvent event = makeQueued("2025-12-10T10:00:00Z", "facebook/react", 123L);
		assertEquals("queued", event.event());
		assertEquals("facebook/react", event.repo());
		assertEquals(123L, event.runId());
		assertNull(event.jobId());
		assertNull(event.stepNumber());
	}

	@Test
	void jobStartedEventIncludesJobIdAndName() {
		WorkflowEvent event = makeJobStarted("2025-12-10T10:00:00Z", "test/repo", 1L, 3L, "build");
		assertEquals("started", event.event());
		assertEquals(3L, event.jobId());
		assertEquals("build", event.job());
		assertNull(event.stepNumber());
	}

	@Test
	void stepFinishedEventHasAllDetails() {
		WorkflowEvent event = makeStepFinished("2025-12-10T10:00:00Z", "test/repo",
							 1L, 5, "Run tests", "success");
		assertEquals(5, event.stepNumber());
		assertEquals("Run tests", event.step());
		assertEquals("success", event.status());
		assertEquals("finished", event.event());
	}

	@Test
	void recordEqualityWorks() {
		WorkflowEvent e1 = makeQueued("2025-12-10T10:00:00Z", "test/repo", 1L);
		WorkflowEvent e2 = makeQueued("2025-12-10T10:00:00Z", "test/repo", 1L);
		assertEquals(e1, e2);
		assertEquals(e1.hashCode(), e2.hashCode());
	}
}