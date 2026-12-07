package main

import (
	"fmt"

	t "github.com/B4N1-com/b4n1-telemetry/sdks/go"
)

// Offline probe: the collector is a server, so the package is proven by
// building a client and reading its ledger — no network, no collector.
func main() {
	client := t.New(t.Options{App: "smoke", URL: "http://127.0.0.1:1", Timeout: 200_000_000})
	if client == nil {
		panic("the installed SDK returned a nil client")
	}
	if client.Stats().URL == "" {
		panic("the installed SDK answered an empty stats url")
	}
	client.Close()
	fmt.Println("ok")
}
