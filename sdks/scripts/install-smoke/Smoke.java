import com.b4n1.telemetry.Client;
import com.b4n1.telemetry.Stats;

/** Consumer probe for the real-install smoke: compiled against the built jar. */
public final class Smoke {
    public static void main(String[] args) {
        Client client = Client.builder()
                .app("smoke")
                .url("http://127.0.0.1:1")
                .timeoutMillis(200)
                .build();
        Stats stats = client.stats();
        if (stats == null) {
            throw new IllegalStateException("the installed SDK returned no ledger");
        }
        client.shutdown();
        System.out.println("ok");
    }
}
