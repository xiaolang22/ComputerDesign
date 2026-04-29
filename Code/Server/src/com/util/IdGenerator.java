package com.util;

import java.util.concurrent.atomic.AtomicLong;

public class IdGenerator {

    private final AtomicLong counter;

    public IdGenerator(long startValue) {
        this.counter = new AtomicLong(startValue);
    }

    public long next() {
        return counter.getAndIncrement();
    }

    public void setIfGreater(long value) {
        counter.updateAndGet(current -> Math.max(current, value + 1));
    }
}
