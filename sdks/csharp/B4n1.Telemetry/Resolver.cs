// Resolver — el nombre que el resto de SDKs del ecosistema expone para resolver
// el motor, aplicado a telemetry: aqui el motor es el colector
// (telemetry-server), y quien lo resuelve de verdad es Collector.Resolve()
// (B4N1_TELEMETRY_SERVER_BIN gana, luego el asset del release verificado por
// SHA-256 y cacheado). Este tipo no reimplementa nada: existe para que la
// entrega se pueda ejercitar con el mismo driver que los demas crates.

namespace B4n1.Telemetry
{
    public static class Resolver
    {
        /// <summary>Ruta del motor (colector) lista para ejecutar.</summary>
        public static string Resolve()
        {
            return Collector.Resolve();
        }

        /// <summary>Plataforma publicada para esta maquina.</summary>
        public static string PlatformKey()
        {
            return Collector.PlatformKey();
        }

        /// <summary>Nombre del asset del release para una plataforma.</summary>
        public static string AssetName(string platform)
        {
            return Collector.AssetName(platform);
        }

        /// <summary>Version del SDK y del asset.</summary>
        public static string Version
        {
            get { return Collector.Version; }
        }
    }
}
