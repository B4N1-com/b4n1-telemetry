# Live stream

`tail --follow` does not poll: it replays the last page, then keeps a
server-sent-events connection open and prints each event the collector stores.

```bash
bash cli.sh telemetry tail --follow          # live
bash cli.sh telemetry tail --follow --poll   # cursor polling (explicit)
curl -N http://127.0.0.1:9450/api/v1/stream  # raw SSE, same auth as the API
```

`--poll` exists because a stream is not always possible (a proxy that buffers,
a very old collector): it says what it is doing instead of pretending to be
live.

## What the stream carries

**Exactly what was stored** — scrubbed and capped — so it cannot leak what the
store would not keep.

- A `: ping` comment every 15 s proves the reader is alive.
- A closed reader frees its slot on the next write.
- At most 16 readers are attached at once
  (`B4N1_TELEMETRY_STREAM_CLIENTS`); beyond that the collector answers
  `503 urn:b4n1:error:stream-full` instead of dropping the connection silently.
- `stats` reports `stream_clients`.
- The stream is scoped by token like every other read: an app reader receives
  only its own app's events, and the heartbeat keeps flowing.

## The TUI consumes it

`telemetry-tui` reads the same stream: a reader thread raises a flag and the
loop redraws on the next tick (60 ms), so an error appears in the panel as it
is stored rather than up to 2 s later. The thread never carries event data —
the panes still read over HTTP, one truth. If the stream dies it reconnects
every second and says so once; against a collector without a stream the
periodic refresh keeps the UI correct.
