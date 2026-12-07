// The b4n1-telemetry Go example: one captured event, flushed to the collector
// named by B4N1_TELEMETRY_URL. It exits non-zero when the event never left the
// queue, so "captured" is never mistaken for "delivered".
package main

import (
	"fmt"
	"os"
	"time"

	telem "github.com/B4N1-com/b4n1-telemetry/sdks/go"
)

func main() {
	telem.Init(telem.Options{App: "example-go"})
	defer telem.Close()

	telem.Capture("error", "hello from the go example", "example", map[string]string{"lang": "go"})

	if !telem.Flush(2 * time.Second) {
		fmt.Println("b4n1-telemetry go example flushed: false")
		os.Exit(1)
	}
	fmt.Println("b4n1-telemetry go example flushed: true")
}
