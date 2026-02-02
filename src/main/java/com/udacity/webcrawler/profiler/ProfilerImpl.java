
package com.udacity.webcrawler.profiler;

import javax.inject.Inject;
import java.io.IOException;
import java.io.Writer;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.ZonedDateTime;
import java.util.Objects;

import static java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME;

/**
 * Concrete implementation of the {@link Profiler}.
 */
final class ProfilerImpl implements Profiler {

    private final Clock clock;
    private final ProfilingState state = new ProfilingState();
    private final ZonedDateTime startTime;

    @Inject
    ProfilerImpl(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
        this.startTime = ZonedDateTime.now(clock);
    }

    @Override
    public <T> T wrap(Class<T> klass, T delegate) {
        Objects.requireNonNull(klass);

        if (!hasProfiledMethods(klass)) {
            throw new IllegalArgumentException(klass.getName() + " does not have any @Profiled methods");
        }

        ProfilingMethodInterceptor interceptor = new ProfilingMethodInterceptor(clock, delegate, state);

        @SuppressWarnings("unchecked")
        T proxy = (T) Proxy.newProxyInstance(
                klass.getClassLoader(),
                new Class<?>[]{klass},
                interceptor);

        return proxy;
    }

    private boolean hasProfiledMethods(Class<?> klass) {
        for (Method method : klass.getDeclaredMethods()) {
            if (method.isAnnotationPresent(Profiled.class)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void writeData(Path path) {
        Objects.requireNonNull(path);

        try (Writer writer = Files.newBufferedWriter(path, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            writeData(writer);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write profiler data to " + path, e);
        }
    }

    @Override
    public void writeData(Writer writer) throws IOException {
        writer.write("Run at " + RFC_1123_DATE_TIME.format(startTime));
        writer.write(System.lineSeparator());
        state.write(writer);
        writer.write(System.lineSeparator());
    }
}