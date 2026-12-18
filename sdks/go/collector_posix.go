//go:build !windows

package b4n1telemetry

import (
	"os/exec"
	"syscall"
)

// setDetached hace que el colector sobreviva a la salida del cliente.
func setDetached(cmd *exec.Cmd) {
	cmd.SysProcAttr = &syscall.SysProcAttr{Setsid: true}
}
