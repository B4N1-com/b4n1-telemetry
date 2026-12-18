<?php
/**
 * CollectorError — error tipado del colector local.
 *
 * El prefijo del mensaje ES el codigo (`telemetry-download-failed`,
 * `telemetry-checksum-mismatch`, `telemetry-unsupported-platform`,
 * `telemetry-binary-not-found`), igual que en el resto del ecosistema: quien
 * captura la excepcion puede ramificar por `code` sin mirar la prosa.
 */

declare(strict_types=1);

namespace B4n1\Telemetry;

final class CollectorError extends \RuntimeException
{
    public string $errorCode;

    public function __construct(string $code, string $message)
    {
        parent::__construct($code . ': ' . $message);
        $this->errorCode = $code;
    }
}
