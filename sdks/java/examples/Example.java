package com.b4n1.telemetry.examples;

import com.b4n1.telemetry.Client;
import com.b4n1.telemetry.Telemetry;
import java.time.Duration;
import java.util.Map;

/**
 * The b4n1-telemetry JVM example: one captured event, flushed to the collector
 * named by B4N1_TELEMETRY_URL. It exits non-zero when the event never left the
 * queue, so "captured" is never mistaken for "delivered".
 */
public final class Example {
    private Example() {
    }

    public static void main(String[] args) {
        Telemetry.init(Client.builder().app("example-java").build());
        Telemetry.capture("error", "hello from the java example", "example", Map.of("lang", "java"));

        boolean flushed = Telemetry.flush(Duration.ofSeconds(2));
        System.out.println("b4n1-telemetry java example flushed: " + flushed);
        Telemetry.shutdown();
        if (!flushed) {
            System.exit(1);
        }
    }
}
