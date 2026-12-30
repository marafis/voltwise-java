package com.marafis.voltwise.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.ai.google.genai.project-id=voltwise-java",
        "spring.ai.google.genai.location=global",
        "spring.ai.model.chat=google-genai",
        "spring.ai.google.genai.chat.model=gemini-3.5-flash"
})
@EnabledIfEnvironmentVariable(named = "VOLTWISE_LIVE_SPIKE", matches = "true")
public class SpringAiLiveTest {

    @Autowired
    ChatClient.Builder chatClientBuilder;

    @Test
    void chatClientAnswers() {
        String answer = chatClientBuilder.build()
                .prompt("Say hello in one short sentence.")
                .call()
                .content();
        System.out.println("SPRING AI ANSWER: " + answer);
        assertThat(answer).isNotBlank();
    }
}
