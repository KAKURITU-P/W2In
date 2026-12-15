# 22. Message Transfer Design (0.2 proposal)

Status: **Proposal. Not implemented. Not normative.**
This document does not change `protocolVersion 1`, the runtime, or any payload
limit. It records the design space and a recommendation for the representative.

## 22.1 Problem

The 0.1 Beta specification advertises payload limits that a client cannot
reach through the 16 KiB message limit:

- `storage.set` value: 64 KiB
- document text: 256 KiB
- `share.text`: 16 KiB
- 16 KiB applies to every Web → Runtime message
- Runtime → Web events have no equivalent hard limit

The effective limits are documented in `docs/04-protocol.md` §4.9. This
proposal addresses what a future specification could do instead of leaving the
asymmetry forever.

## 22.2 Goals and non-goals

Goals:

- Keep the 16 KiB control-message limit and its DoS bound.
- Let an Input transfer a payload up to the declared per-kind limit.
- Work in both directions.
- Preserve atomicity: no partial storage value, no partial document write.
- Bind transfers to the session, permission state and generation.
- Allow old Inputs and old Runtimes to keep working.
- Require no particular OS, WebView or SDK.

Non-goals:

- Raising the general 16 KiB limit.
- Transferring RDP frames, credentials, files or arbitrary host state.
- Replacing the permission model.
- Mandating the official SDK.

## 22.3 Logical separation

```text
Control message (always <= 16 KiB encoded)
  - handshake, permissions, key/pointer/text, acks, errors, small events

Bulk transfer (a sequence of control-sized messages)
  - a logical payload up to the per-kind limit
  - owned by one session and one request
  - reassembled, checked and committed as one operation
```

A bulk payload is never a field of a control message. It is a transfer with its
own lifecycle. This keeps the parser's per-message bound independent of the
payload size.

## 22.4 Message sketch

Names are provisional.

```text
data.begin  { v:1, type:"data.begin", transferId, kind, totalBytes,
              requestId?, sha256?, chunkBytes? }
data.chunk  { v:1, type:"data.chunk", transferId, index, text }
data.end    { v:1, type:"data.end", transferId }
data.cancel { v:1, type:"data.cancel", transferId, reason? }
```

- `transferId`: 1..64 characters, `^[A-Za-z0-9._-]+$`, unique per session and
  direction.
- `kind`: `storage.value`, `document.open`, `document.save`, `share.text`.
  The direction is implied by the sender.
- `totalBytes`: UTF-8 bytes of the logical payload, after reassembly.
- `requestId`: correlates with the existing operation (`storage.set`,
  `document.save`, ...).
- `sha256`: optional final check. If present, a mismatch discards the transfer.
- `index`: 0-based, contiguous, no gaps or duplicates.
- `text`: a chunk of the logical payload. The encoded message, not the chunk
  alone, must be <= 16 KiB.

Each `data.*` message gets the normal synchronous ack. The final operation
result is still `storage.ack` / `document.result` / the existing error event.

## 22.5 Rules

1. **Capability first.** The Runtime advertises `transfer.chunked-v1` in
   `session.ready.capabilities`. A package MUST NOT send `data.*` unless the
   capability is present. A Runtime that does not support it rejects `data.*`
   as an unknown message type.
2. **One owner.** A transfer belongs to one session generation and one
   request. It is discarded on stop, package switch, permission revocation,
   trust change or session close.
3. **Bounded state.** At most two concurrent inbound transfers and two
   outbound transfers per session (or a lower advertised number). A transfer
   counts against a per-session byte budget.
4. **Ordered.** Chunks are sent in order. Out-of-order, duplicate, missing or
   extra chunks fail the transfer.
5. **Exact size.** The receiver rejects a chunk that would exceed
   `totalBytes`, and rejects `data.end` if the assembled size is not
   `totalBytes`.
6. **Hash optional.** If `sha256` is present, verify it before commit.
7. **Atomic commit.**
   - `storage`: write the complete value once, at `data.end`, then return
     `storage.ack`.
   - `document.save`: write to a temporary target, verify, then rename or
     publish at `data.end`.
   - `document.open` / `storage.value`: deliver the value only after complete
     reassembly.
8. **Permission re-check.** Check the permission at `data.begin` and again
   immediately before commit. A revocation cancels the transfer.
9. **Timeout.** An inactivity timeout and a total timeout are advertised in
   `limits`. Expired transfers are discarded and reported.
10. **No replay.** A cancelled or failed transfer is not resumed after
    reconnect or background/foreground. The Input starts a new one.
11. **Backpressure.** The sender waits for each chunk ack. The Runtime may
    return `rate_limited` or `transfer_busy`.
12. **No logging of payloads.** Log metadata (kind, bytes, outcome), not the
    content.

## 22.6 Resource analysis

Worst-case bounds (proposal):

| Item | Bound |
| --- | --- |
| One chunk message | 16 KiB encoded |
| Chunk payload | about 8 KiB (leaves envelope room) |
| One storage transfer | 64 KiB |
| One document transfer | 256 KiB |
| One share transfer | 16 KiB |
| Concurrent transfers | 2 per direction |
| Per-session transfer budget | 1 MiB (proposal) |
| Chunk count for 256 KiB | 32 |

- The current inbound bound is 16 KiB × 400 msg/s = 6.4 MiB/s. Chunking does not
  raise the per-message bound; it adds a total-bytes bound and state.
- A 1 MiB session budget and a 30 s timeout cap the memory a package can keep
  alive.
- Storage needs the full value in memory (64 KiB). Document save can stream to
  a temporary file.
- JSON escaping can shrink the usable chunk text: quotes, backslashes and
  control characters expand. The chunk limit must be measured on the encoded
  message, not on the raw text.
- Runtime → Web events additionally pass through `JSONObject.quote` in the
  reference implementation. A future transfer API should avoid double escaping
  by passing structured data or by bounding the final JavaScript string.

## 22.7 Existing Input data

- W2In-Pads VN/FX use `storage.set` for presets, key mappings and FX state.
- Because the current Runtime rejects a client message over 16 KiB, any value
  that was actually saved through this Runtime is at most about 16 KiB (minus
  the envelope). This is a logical bound, not a measurement of each preset.
- Values imported from another runtime or restored from a backup could be
  larger. Storage total can be 256 KiB across many keys, each within the
  per-message limit.
- The W2In-Pads package archives are about 57–59 KiB; that is package size, not
  saved-value size.
- Third-party Input data is unknown, but the same per-message bound applies if
  it ran on this Runtime.
- Before any limit change, measure real presets on a device and record the
  byte lengths. This proposal does not change limits.

## 22.8 Interoperability

| Runtime | Package / SDK | Result |
| --- | --- | --- |
| Old (v1, no capability) | Old Input | Unchanged |
| Old | New SDK that checks the capability | Falls back to one message; large payload still fails |
| New (chunking) | Old Input | Unchanged; old Input never sends `data.*` |
| New | New SDK | Transparent chunking for large payloads |
| New | Third-party client with its own chunking | Works if it follows the same messages |
| Old | Package that sends `data.*` without checking | Rejected as unknown message type (package bug) |

## 22.9 Protocol v1 extension vs protocol v2

### Option A: v1 capability extension

- Add `data.*` to protocol 1, gated by `transfer.chunked-v1`.
- `protocolVersion` stays 1.
- Old Runtimes reject the new messages, but a correct package checks the
  capability first.
- `manifest.protocol` stays `{min:1,max:1}`.
- A package that cannot work without chunking must degrade or show an error.

Pros:

- No version bump for an additive, capability-gated feature.
- Existing packages and Runtimes keep their meaning.
- The capability is the real negotiation.
- Matches the existing `capabilities` design.

Cons:

- "Protocol 1" no longer has a single fixed message set; conformance depends on
  advertised capabilities.
- A package cannot declare a required capability in the manifest (it could add
  an optional field in 0.2, but old Runtimes ignore it).
- Error handling for old Runtimes must be specified.

### Option B: protocol v2

- `protocolVersion = 2`; the handshake and manifest range express 1..2.
- A v2 Runtime supports v1 sessions for old packages and v2 for new ones.
- Chunking could be mandatory or capability-gated inside v2.

Pros:

- Clean separation of the message set.
- A package can require `min:2` and be rejected early by a v1 Runtime.
- A place to fix other v1 issues (separate `error.code`/`detail`, required
  fields, byte-length semantics).

Cons:

- More implementation and testing: two protocol versions, two handshakes.
- Existing packages declare `max:1`; the Runtime must still run them as v1.
- The version bump alone does not solve the 16 KiB design; the transfer
  messages are still needed.
- It may encourage a large, risky "v2" change instead of a small extension.

### Recommendation

**Use Option A (v1 capability extension) for chunked transfer.** It is smaller,
backward compatible and matches the existing capability model. Reserve
protocol 2 for a future change that actually breaks v1 semantics:

- separating `error.code` and `error.detail`,
- making required fields strict,
- changing the meaning of an existing message,
- a binary framing change.

If the representative wants a manifest-level "required capability" field, add
it as an optional 0.2 manifest field and keep runtime feature detection as the
enforcement.

## 22.10 What is not decided

1. Whether chunking is adopted at all.
2. The exact chunk size (8 KiB proposed).
3. The per-session transfer budget and timeout.
4. Whether runtime → client bulk events use the same transfer messages.
5. Whether a required-capability manifest field is added.
6. Whether `storage.set` keeps a 64 KiB limit or a smaller one after measurement.
7. Whether protocol 2 is reserved now or later.

## 22.11 Impact of this document

No code, schema, protocol or runtime change. Existing Inputs, W2IN Box beta.9,
W2In-Pads 1.0.0, SWingRDP and WingRDP are unaffected.
