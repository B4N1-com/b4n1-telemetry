# frozen_string_literal: true

# resolver.rb — el nombre que el resto de SDKs del ecosistema expone para
# resolver el motor, aplicado a telemetry: aqui el motor es el colector
# (`telemetry-server`), y quien lo resuelve de verdad es collector.rb
# (`resolve_collector`: B4N1_TELEMETRY_BIN gana, luego el asset del release
# verificado por SHA-256 y cacheado). No reimplementa nada.
require_relative 'collector'

module B4n1TelemetryResolver
  module_function

  def binary_path
    B4n1Telemetry::Collector.resolve_collector
  end
end
