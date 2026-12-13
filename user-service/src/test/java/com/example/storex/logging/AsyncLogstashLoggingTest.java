package com.example.storex.logging;

import ch.qos.logback.classic.AsyncAppender;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import ch.qos.logback.core.AppenderBase;
import net.logstash.logback.appender.LogstashTcpSocketAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class AsyncLogstashLoggingTest {

    private static final org.slf4j.Logger log = LoggerFactory.getLogger(AsyncLogstashLoggingTest.class);

    @Test
    void asyncLogstashAppenderIsConfiguredCorrectly() {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        Logger rootLogger = context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);

        Appender<ILoggingEvent> asyncAppender = rootLogger.getAppender("ASYNC_LOGSTASH");
        AsyncAppender async = assertInstanceOf(AsyncAppender.class, asyncAppender);
        assertTrue(async.isNeverBlock(), "AsyncAppender must not block application threads");
        assertEquals(8192, async.getQueueSize());
        assertEquals(0, async.getDiscardingThreshold());
        assertFalse(async.isIncludeCallerData());

        Appender<ILoggingEvent> tcpAppender = async.getAppender("LOGSTASH");
        assertNotNull(tcpAppender);
        assertInstanceOf(LogstashTcpSocketAppender.class, tcpAppender);

        log.info("StoreX AsyncAppender test log from user-service");
    }

    @Test
    void asyncAppenderDoesNotBlockCallerWhenDownstreamIsSlow() throws InterruptedException {
        LoggerContext context = new LoggerContext();
        try {
            AtomicInteger processedCount = new AtomicInteger(0);

            AppenderBase<ILoggingEvent> slowDownstream = new AppenderBase<>() {
                @Override
                protected void append(ILoggingEvent eventObject) {
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    processedCount.incrementAndGet();
                }
            };
            slowDownstream.setName("SLOW_DOWNSTREAM");
            slowDownstream.setContext(context);
            slowDownstream.start();

            AsyncAppender asyncAppender = new AsyncAppender();
            asyncAppender.setName("ASYNC_TEST");
            asyncAppender.setContext(context);
            asyncAppender.setQueueSize(8192);
            asyncAppender.setDiscardingThreshold(0);
            asyncAppender.setNeverBlock(true);
            asyncAppender.addAppender(slowDownstream);
            asyncAppender.start();

            Logger logger = context.getLogger("async.slow.test");
            logger.setAdditive(false);
            logger.addAppender(asyncAppender);

            long startNanos = System.nanoTime();
            for (int i = 0; i < 500; i++) {
                logger.info("Sale traffic log event #{}", i);
            }
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);

            assertTrue(elapsedMs < 1000,
                    "Caller thread should enqueue 500 logs asynchronously without waiting 25s; took " + elapsedMs + "ms");
            assertTrue(processedCount.get() < 500,
                    "Slow downstream should still be draining asynchronously in the background");
        } finally {
            context.stop();
        }
    }
}
