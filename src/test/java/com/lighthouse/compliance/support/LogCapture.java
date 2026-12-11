package com.lighthouse.compliance.support;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.LoggerFactory;

public final class LogCapture extends AppenderBase<ILoggingEvent> implements AutoCloseable {

    private static final String ROOT_PACKAGE = "com.lighthouse.compliance";

    private final List<ILoggingEvent> events = new CopyOnWriteArrayList<>();
    private final Logger logger;

    private LogCapture(Logger logger) {
        this.logger = logger;
    }

    public static LogCapture capture() {
        Logger logger = (Logger) LoggerFactory.getLogger(ROOT_PACKAGE);
        LogCapture capture = new LogCapture(logger);
        capture.setContext(logger.getLoggerContext());
        capture.start();
        logger.addAppender(capture);
        return capture;
    }

    public List<ILoggingEvent> withMessage(String message) {
        return events.stream().filter(event -> event.getFormattedMessage().equals(message)).toList();
    }

    public static String correlationId(ILoggingEvent event) {
        return event.getMDCPropertyMap().get("correlationId");
    }

    public static Object value(ILoggingEvent event, String key) {
        return event.getKeyValuePairs() == null ? null : event.getKeyValuePairs().stream()
                .filter(pair -> Objects.equals(pair.key, key))
                .map(pair -> pair.value)
                .findFirst()
                .orElse(null);
    }

    @Override
    protected void append(ILoggingEvent event) {
        events.add(event);
    }

    @Override
    public void close() {
        logger.detachAppender(this);
        stop();
    }
}
