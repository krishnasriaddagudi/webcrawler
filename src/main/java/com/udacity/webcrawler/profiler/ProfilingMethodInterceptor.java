package com.udacity.webcrawler.profiler;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * A method interceptor that checks whether {@link Method}s are annotated with the {@link Profiled}
 * annotation. If they are, the method interceptor records how long the method invocation took.
 */
final class ProfilingMethodInterceptor implements InvocationHandler {

    private final Clock clock;
    private final Object delegate;
    private final ProfilingState state;

    ProfilingMethodInterceptor(Clock clock, Object delegate, ProfilingState state) {
        this.clock = Objects.requireNonNull(clock);
        this.delegate = Objects.requireNonNull(delegate);
        this.state = Objects.requireNonNull(state);
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        Object result;
        Instant start = null;
        boolean isProfiled = method.isAnnotationPresent(Profiled.class);

        if (isProfiled) {
            start = clock.instant();
        }

        try {
            result = method.invoke(delegate, args);
        } catch (InvocationTargetException e) {
            if (isProfiled && start != null) {
                Duration duration = Duration.between(start, clock.instant());
                state.record(delegate.getClass(), method, duration);
            }
            throw e.getTargetException();
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        if (isProfiled && start != null) {
            Duration duration = Duration.between(start, clock.instant());
            state.record(delegate.getClass(), method, duration);
        }

        return result;
    }
}