package com.marafis.voltwise.agent;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AgentModuleSmokeTest {

    @Test
    void adkIsOnTheClasspath() throws Exception {
        // Story 1.2 replaces this with a real hello-agent against Gemini on Gemini Enterprise Agent Platform.
        assertThat(Class.forName("com.google.adk.agents.LlmAgent")).isNotNull();
    }
}
