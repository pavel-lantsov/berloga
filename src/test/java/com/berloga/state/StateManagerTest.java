package com.berloga.state;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StateManagerTest {

	@Test
	void newRepoReturnsNullTimestamp() {
		StateManager manager = new StateManager();
		assertNull(manager.getLastTimestamp("new/repo"));
	}

	@Test
	void canUpdateAndRetrieveTimestamp() {
		StateManager manager = new StateManager();
		manager.updateLastTimestamp("test/repo", "2025-12-10T10:00:00Z");
		assertEquals("2025-12-10T10:00:00Z", manager.getLastTimestamp("test/repo"));
	}

	@Test
	void runNotProcessedByDefault() {
		StateManager manager = new StateManager();
		assertFalse(manager.isRunProcessed("test/repo", 123L));
	}

	@Test
	void canMarkRunAsProcessed() {
		StateManager manager = new StateManager();
		manager.markRunProcessed("test/repo", 123L);
		assertTrue(manager.isRunProcessed("test/repo", 123L));
	}

	@Test
	void differentReposHaveIndependentState() {
		StateManager manager = new StateManager();
		manager.updateLastTimestamp("repo1", "2025-12-10T10:00:00Z");
		manager.updateLastTimestamp("repo2", "2025-12-10T11:00:00Z");

		assertEquals("2025-12-10T10:00:00Z", manager.getLastTimestamp("repo1"));
		assertEquals("2025-12-10T11:00:00Z", manager.getLastTimestamp("repo2"));
	}

	@Test
	void processedRunsArePerRepo() {
		StateManager manager = new StateManager();
		manager.markRunProcessed("repo1", 100L);
		manager.markRunProcessed("repo2", 200L);

		assertTrue(manager.isRunProcessed("repo1", 100L));
		assertFalse(manager.isRunProcessed("repo1", 200L));
		assertTrue(manager.isRunProcessed("repo2", 200L));
	}

	@Test
	void trimmingKeepsMostRecent() {
		StateManager manager = new StateManager();
		for (long i = 1; i <= 101; i++) {
			manager.markRunProcessed("test/repo", i);
		}
		assertTrue(manager.isRunProcessed("test/repo", 101L));
		assertTrue(manager.isRunProcessed("test/repo", 52L));
		assertFalse(manager.isRunProcessed("test/repo", 1L));
	}
}