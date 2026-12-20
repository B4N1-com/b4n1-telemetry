package com.b4n1.telemetry;

/**
 * Resolver — el nombre que el resto de SDKs del ecosistema expone para
 * resolver el motor, aplicado a telemetry: aqui el motor es el colector
 * ({@code telemetry-server}), y quien lo resuelve de verdad es
 * {@link Collector#resolve()} (B4N1_TELEMETRY_BIN gana, luego el asset del
 * release verificado por SHA-256 y cacheado). No reimplementa nada.
 */
public final class Resolver {

    private Resolver() {
    }

    /** Ruta del motor (colector) lista para ejecutar. */
    public static String resolve() {
        return Collector.resolve().toString();
    }
}
