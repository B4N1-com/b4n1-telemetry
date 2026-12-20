'use strict';
/**
 * resolver.js — el nombre que el resto de SDKs del ecosistema expone para
 * resolver el motor, aplicado a telemetry: aqui el motor es el colector
 * (`telemetry-server`), y quien lo resuelve de verdad es collector.js
 * (`resolveCollector`: B4N1_TELEMETRY_BIN gana, luego el asset del release
 * verificado por SHA-256 y cacheado). Este modulo no reimplementa nada: existe
 * para que la entrega se pueda ejercitar con el mismo driver que los demas
 * crates.
 */
const { resolveCollector } = require('./collector');

async function resolve() {
  return resolveCollector();
}

module.exports = { resolve, resolveAsync: resolve };
