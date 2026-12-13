package com.example.storex.logging;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.util.LogbackMDCAdapter;
import ch.qos.logback.core.Appender;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy;
import ch.qos.logback.core.util.FileSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class LogRotationTest {

    @Test
    void rollingFileAppenderIsConfiguredForDailyAndSizeRotation() {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        Logger rootLogger = context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);

        Appender<ILoggingEvent> fileAppender = rootLogger.getAppender("FILE");
        RollingFileAppender<ILoggingEvent> rollingAppender = assertInstanceOf(RollingFileAppender.class, fileAppender);

        SizeAndTimeBasedRollingPolicy<?> policy =
                assertInstanceOf(SizeAndTimeBasedRollingPolicy.class, rollingAppender.getRollingPolicy());
        assertEquals(30, policy.getMaxHistory());
        assertTrue(policy.getFileNamePattern().endsWith("application-%d{yyyy-MM-dd}.%i.log"));
    }

    @Test
    void rotatesIntoIndexedDailyLogFilesWhenSizeLimitExceeded(@TempDir Path tempDir) throws IOException, InterruptedException {
        LoggerContext context = new LoggerContext();
        context.setMDCAdapter(new LogbackMDCAdapter());
        try {
            PatternLayoutEncoder encoder = new PatternLayoutEncoder();
            encoder.setContext(context);
            encoder.setPattern("%d{yyyy-MM-dd HH:mm:ss.SSS} %-5level [%thread] %logger{36} - %msg%n");
            encoder.start();

            RollingFileAppender<ILoggingEvent> appender = new RollingFileAppender<>();
            appender.setContext(context);
            appender.setName("ROTATE_TEST");
            appender.setFile(tempDir.resolve("application.log").toString());
            appender.setEncoder(encoder);

            SizeAndTimeBasedRollingPolicy<ILoggingEvent> policy = new SizeAndTimeBasedRollingPolicy<>();
            policy.setContext(context);
            policy.setParent(appender);
            policy.setFileNamePattern(tempDir.resolve("application-%d{yyyy-MM-dd}.%i.log").toString());
            policy.setMaxFileSize(FileSize.valueOf("10KB"));
            policy.setMaxHistory(30);
            policy.setTotalSizeCap(FileSize.valueOf("1MB"));
            appender.setRollingPolicy(policy);
            policy.start();
            appender.start();

            Logger logger = context.getLogger("rotation.test");
            logger.setAdditive(false);
            logger.addAppender(appender);

            for (int burst = 0; burst < 3; burst++) {
                for (int i = 0; i < 120; i++) {
                    logger.info("Log rotation payload burst={} line={} - simulating production traffic to trigger rolling",
                            burst, i);
                }
                Thread.sleep(50);
            }
        } finally {
            context.stop();
        }

        List<String> files;
        try (var stream = Files.list(tempDir)) {
            files = stream.map(p -> p.getFileName().toString()).sorted().toList();
        }

        Pattern rolledPattern = Pattern.compile("^application-\\d{4}-\\d{2}-\\d{2}\\.\\d+\\.log$");
        List<String> rolledFiles = files.stream().filter(name -> rolledPattern.matcher(name).matches()).toList();

        assertTrue(files.contains("application.log"), "Active application.log should exist");
        assertTrue(rolledFiles.size() >= 2,
                "Expected multiple rolled files matching application-YYYY-MM-DD.<idx>.log, got: " + files);
    }
}
