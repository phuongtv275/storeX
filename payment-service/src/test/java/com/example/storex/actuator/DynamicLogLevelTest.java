package com.example.storex.actuator;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DynamicLogLevelTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void changesComStorexPaymentLogLevelToDebugWithoutRestart() throws Exception {
        try {
            mockMvc.perform(get("/actuator/loggers/com.storex.payment"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.effectiveLevel").value("INFO"));

            mockMvc.perform(post("/actuator/loggers/com.storex.payment")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"configuredLevel\":\"DEBUG\"}"))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get("/actuator/loggers/com.storex.payment"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.configuredLevel").value("DEBUG"))
                    .andExpect(jsonPath("$.effectiveLevel").value("DEBUG"));
        } finally {
            mockMvc.perform(post("/actuator/loggers/com.storex.payment")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"configuredLevel\":null}"))
                    .andExpect(status().isNoContent());
        }
    }
}
