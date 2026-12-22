# frozen_string_literal: true

# collector.rb — el CUADERNO, traido y arrancado por el cliente al primer uso.
#
# El paquete publicado es la pluma: manda eventos por HTTP. El colector
# (`telemetry-server`) viaja como asset del release; sin el, los eventos se
# quedaban en cola y se perdian. Mismo contrato que el resto del ecosistema
# (b4n1-audit 70feb433c): B4N1_TELEMETRY_SERVER_BIN gana, cache re-verificado
# por SHA-256, primer uso descarga asset + SHA256SUMS del MISMO tag.

require 'digest'
require 'fileutils'
require 'json'
require 'net/http'
require 'rbconfig'
require 'socket'
require 'uri'

module B4n1Telemetry
  module Collector
    BIN_ENV   = 'B4N1_TELEMETRY_SERVER_BIN'
    CACHE_ENV = 'B4N1_TELEMETRY_CACHE_DIR'
    BASE_ENV  = 'B4N1_TELEMETRY_RELEASE_BASE_URL'
    OFF_ENV   = 'B4N1_TELEMETRY_LOCAL_SERVER'
    CRATE     = 'b4n1-telemetry'
    ASSET     = 'telemetry-server'
    DEFAULT_BASE = 'https://github.com/B4N1-com/b4n1-telemetry/releases/download'
    PUBLISHED = %w[linux-amd64 linux-arm64 linux-ia32 macos-x64 macos-arm64
                   windows-amd64 windows-ia32].freeze

    class ResolveError < StandardError; end

    module_function

    def version
      @version ||= File.read(File.expand_path('../VERSION', __dir__)).strip
    rescue StandardError
      '0.1.5'
    end

    def platform_key
      host = RbConfig::CONFIG['host_os']
      cpu  = RbConfig::CONFIG['host_cpu']
      arch = case cpu
             when /x86_64|amd64/ then 'amd64'
             when /aarch64|arm64/ then 'arm64'
             when /i[3-6]86|x86/ then 'ia32'
             end
      return nil unless arch

      case host
      when /linux/  then "linux-#{arch}"
      when /darwin/ then "macos-#{arch}"
      when /mswin|mingw/ then "windows-#{arch}"
      end
    end

    def asset_name(plat)
      plat.start_with?('windows-') ? "#{ASSET}-#{plat}.exe" : "#{ASSET}-#{plat}"
    end

    def cache_root
      override = ENV.fetch(CACHE_ENV, '').strip
      return override unless override.empty?

      base = ENV['XDG_CACHE_HOME'] || File.join(Dir.home, '.cache')
      File.join(base, 'b4n1', CRATE, version)
    end

    def sha256(path)
      Digest::SHA256.file(path).hexdigest
    end

    def download(url, dest)
      uri = URI.parse(url)
      res = Net::HTTP.get_response(uri)
      raise "HTTP #{res.code}" unless res.code == '200'

      File.binwrite(dest, res.body)
    end

    def read_sums(text, asset)
      text.each_line do |line|
        m = line.strip.match(/\A([a-f0-9]{64})\s+\*?(.+)\z/)
        return m[1] if m && File.basename(m[2]) == asset
      end
      nil
    end

    # Descarga/cachea/verifica el colector y devuelve su ruta.
    def resolve_collector
      # B4N1_TELEMETRY_BIN es el nombre uniforme del ecosistema; el nombre
      # propio del colector sigue valiendo como alias.
      explicit = ENV.fetch('B4N1_TELEMETRY_BIN', '').strip
      explicit = ENV.fetch(BIN_ENV, '').strip if explicit.empty?
      unless explicit.empty?
        unless File.file?(explicit)
          raise ResolveError, "telemetry-binary-not-found: #{BIN_ENV}=#{explicit} no existe (la variable es la puerta offline)"
        end
        return explicit
      end

      plat = platform_key
      unless plat && PUBLISHED.include?(plat)
        raise ResolveError, "telemetry-unsupported-platform: #{RbConfig::CONFIG['host_os']}/#{RbConfig::CONFIG['host_cpu']} fuera de la matriz"
      end

      asset = asset_name(plat)
      dir   = File.join(cache_root, plat)
      file  = File.join(dir, asset)
      sums  = File.join(dir, 'SHA256SUMS')
      base  = ENV.fetch(BASE_ENV, DEFAULT_BASE).sub(%r{/\z}, '')

      if File.file?(file) && File.file?(sums)
        want = read_sums(File.read(sums), asset)
        return file if want && want == sha256(file)
      end

      FileUtils.mkdir_p(dir)
      begin
        download("#{base}/v#{version}/#{asset}", file)
        download("#{base}/v#{version}/SHA256SUMS", sums)
      rescue StandardError => e
        raise ResolveError, "telemetry-download-failed: no se pudo descargar #{asset} desde #{base}/v#{version} (#{e.message}). pon #{asset} y SHA256SUMS en #{dir} o define #{BIN_ENV}"
      end

      want = read_sums(File.read(sums), asset)
      got  = sha256(file)
      if want.nil? || want != got
        FileUtils.rm_f(file)
        raise ResolveError, "telemetry-checksum-mismatch: #{asset} esperado #{want || '<sin linea>'} y recibido #{got}; NO se ejecuta"
      end
      File.chmod(0o755, file)
      file
    end

    def answers?(url)
      uri = URI.parse("#{url}/api/v1/stats")
      res = Net::HTTP.start(uri.host, uri.port, open_timeout: 1.5, read_timeout: 1.5) do |h|
        h.get(uri.request_uri)
      end
      res.code == '200'
    rescue StandardError
      false
    end

    def free_port
      srv = TCPServer.new('127.0.0.1', 0)
      port = srv.addr[1]
      srv.close
      port
    end

    # URL del colector local, arrancandolo la primera vez. nil si esta apagado.
    def ensure_local_collector
      off = ENV.fetch(OFF_ENV, '').strip.downcase
      return nil if %w[0 off false no].include?(off)

      state = File.join(cache_root, 'local-server.json')
      if File.file?(state)
        begin
          prev = JSON.parse(File.read(state))
          pid = prev['pid'].to_i
          url = prev['url'].to_s
          if pid.positive? && !url.empty?
            begin
              Process.kill(0, pid)
              return url if answers?(url)
            rescue Errno::ESRCH, Errno::EPERM
              nil
            end
          end
        rescue StandardError
          nil
        end
      end

      bin  = resolve_collector
      port = free_port
      url  = "http://127.0.0.1:#{port}"
      data = File.join(cache_root, 'data')
      FileUtils.mkdir_p(data)
      log  = File.join(cache_root, 'collector.log')
      pid  = Process.spawn(bin, port.to_s, data, %i[out err] => [log, 'a'], pgroup: true)
      Process.detach(pid)

      deadline = Time.now + ENV.fetch('B4N1_TELEMETRY_READY_TIMEOUT', '25').to_f
      while Time.now < deadline
        if answers?(url)
          File.write(state, JSON.generate('pid' => pid, 'url' => url, 'binary' => bin))
          return url
        end
        sleep 0.2
      end
      begin
        Process.kill('TERM', -pid)
      rescue StandardError
        nil
      end
      raise ResolveError, "telemetry-collector-timeout: no contesto en #{url}; mira #{log}"
    end
  end
end
