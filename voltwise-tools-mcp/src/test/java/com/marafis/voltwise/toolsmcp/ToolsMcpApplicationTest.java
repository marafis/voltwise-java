package com.marafis.voltwise.toolsmcp;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "VOLTWISE_JWT_SECRET=12345678901234567890123456789012")
@AutoConfigureMockMvc
class ToolsMcpApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {}

    @Test
    void mcpEndpointRequiresBearerToken() throws Exception {
        mockMvc.perform(get("/mcp"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mcpEndpointRejectsInvalidBearerToken() throws Exception {
        mockMvc.perform(get("/mcp").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void jwtDecoderRejectsShortSecret() {
        assertThatThrownBy(() -> new ToolsMcpApplication().jwtDecoder("too-short"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("VOLTWISE_JWT_SECRET must be at least 32 characters");
    }
}
