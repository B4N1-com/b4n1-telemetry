<?php

// Resolver — el nombre que el resto de SDKs del ecosistema expone para
// resolver el motor, aplicado a telemetry: aqui el motor es el colector
// (telemetry-server), y quien lo resuelve de verdad es Collector::resolve()
// (B4N1_TELEMETRY_BIN gana, luego el asset del release verificado por
// SHA-256 y cacheado). Esta clase no reimplementa nada: existe para que la
// entrega se pueda ejercitar con el mismo driver que los demas crates.

namespace B4n1\Telemetry;

require_once __DIR__ . '/CollectorError.php';
require_once __DIR__ . '/Collector.php';

final class Resolver
{
    /** Ruta del motor (colector) lista para ejecutar. */
    public static function binaryPath(): string
    {
        return Collector::resolve();
    }
}
