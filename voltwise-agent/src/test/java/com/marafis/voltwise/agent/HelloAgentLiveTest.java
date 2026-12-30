package com.marafis.voltwise.agent;

import com.google.adk.agents.LlmAgent;
import com.google.adk.runner.InMemoryRunner;
import com.google.adk.sessions.Session;
import com.google.genai.types.Content;
import com.google.genai.types.Part;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "VOLTWISE_LIVE_SPIKE", matches = "true")
public class HelloAgentLiveTest {

    @Test
    void helloAgentAnswers() {
        /*
         * LlmAgent.builder() - an agent is name + description + model + instruction.
         * The model string is resolved by ADK; Our env vars route it to Gemini Enterprise Agent Platform
         * in europe-west4 with ADC, no API key in code.
        **/

        LlmAgent agent = LlmAgent.builder()
                .name("voltwise-hello")
                .description("VoltWise compatibility spike agent")
                .model("gemini-3.5-flash")
                .instruction("Answer in one short sentence.")
                .build();

        /*
        * InMemoryRunner - runs the agent and owns sessions.
        * In production this becomes a persistent session service; for learning, memory is fine.
        **/
        InMemoryRunner runner = new InMemoryRunner(agent);

        /*
        * createSession(...).blockingGet() - ADK Java is reactive (RxJava);
        * blockingGet/blockingForEach are how we bridge to plain synchronous code.
        * */
        Session session = runner.sessionService()
                .createSession(runner.appName(), "marafis")
                .blockingGet();

        StringBuilder answer = new StringBuilder();
        runner.runAsync("marafis", session.id(),
                        Content.fromParts(Part.fromText("Say hello and name the region you run in, if you know it.")))
                .blockingForEach(event  -> {
                    /*
                      Events stream back; finalResponse() marks the completed answer vs partial events.
                      This event model is the core ADK concept - everything later (tools, approvals) rides on it.
                    **/
                    if (event.finalResponse()) {
                        answer.append(event.stringifyContent());
                    }
                });
        System.out.println("AGENT ANSWER: " + answer);

        assertThat(answer.toString()).isNotBlank();
    }
}
