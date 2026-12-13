package com.example.storex.filter;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.storex.service.impl.PaymentServiceImpl;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RequestIdFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void generatesUuidRequestIdAndPropagatesAcrossControllerAndServiceLogs() throws Exception {
        Logger controllerLogger = (Logger) LoggerFactory.getLogger("com.storex.payment");
        Logger serviceLogger = (Logger) LoggerFactory.getLogger(PaymentServiceImpl.class);

        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        controllerLogger.addAppender(listAppender);
        serviceLogger.addAppender(listAppender);

        try {
            MvcResult result = mockMvc.perform(get("/api/payments/999"))
                    .andExpect(status().isNotFound())
                    .andExpect(header().exists(RequestIdFilter.REQUEST_ID_HEADER))
                    .andReturn();

            String requestId = result.getResponse().getHeader(RequestIdFilter.REQUEST_ID_HEADER);
            assertNotNull(requestId);
            assertEquals(requestId, UUID.fromString(requestId).toString());

            assertTrue(listAppender.list.stream().anyMatch(e ->
                    e.getLoggerName().equals("com.storex.payment")
                            && requestId.equals(e.getMDCPropertyMap().get(RequestIdFilter.REQUEST_ID_KEY))));

            assertTrue(listAppender.list.stream().anyMatch(e ->
                    e.getFormattedMessage().contains("Transaction Failed: Payment not found with id=999")
                            && requestId.equals(e.getMDCPropertyMap().get(RequestIdFilter.REQUEST_ID_KEY))));

            assertNull(MDC.get(RequestIdFilter.REQUEST_ID_KEY), "MDC must be cleared after request finishes");
        } finally {
            controllerLogger.detachAppender(listAppender);
            serviceLogger.detachAppender(listAppender);
        }
    }

    @Test
    void propagatesIncomingXRequestIdHeader() throws Exception {
        Logger controllerLogger = (Logger) LoggerFactory.getLogger("com.storex.payment");
        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        controllerLogger.addAppender(listAppender);

        try {
            mockMvc.perform(get("/api/payments").header(RequestIdFilter.REQUEST_ID_HEADER, "trace-storex-999"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(RequestIdFilter.REQUEST_ID_HEADER, "trace-storex-999"));

            assertTrue(listAppender.list.stream().anyMatch(e ->
                    "trace-storex-999".equals(e.getMDCPropertyMap().get(RequestIdFilter.REQUEST_ID_KEY))));
            assertNull(MDC.get(RequestIdFilter.REQUEST_ID_KEY));
        } finally {
            controllerLogger.detachAppender(listAppender);
        }
    }
}
