# 18. Response: `pointer.move` scaling

To: W2In-Pads Input development
Status: resolved as a documentation error. No transport code change.

## 18.1 Investigation

Checked at `f933ebd` and `6745eff`:

- `runtime-core/.../Session.kt`: `pointer.move` reads `dx`/`dy` as integers,
  rejects values outside ±2048, and forwards `InputEvent.PointerMove` unchanged.
- `transport-legacy/.../LegacyTcpTransport.kt`:
  `PointerMove` becomes `{"t":"mouse","dx":event.dx,"dy":event.dy}`.
  There is no multiplication.
- `sdk/w2in-sdk.js`: `pointer.move` rounds to integers and posts them.
  There is no scale factor.
- `schemas/protocol.schema.json`: `dx`/`dy` are integers in ±2048.
- WingRDP Display: its mouse handler applies `SENSITIVITY=2` to received
  `dx`/`dy`.

The earlier statement that the legacy adapter doubles deltas was wrong.
It came from stale analysis notes, not from the current source.

## 18.2 Correct model

```text
Input package
  produces a relative delta (its own gesture sensitivity is allowed)
        |
        v
SDK
  rounds to integer, no scale
        |
        v
Runtime Core
  validates range, no scale
        |
        v
Transport
  encodes the host protocol, no cursor sensitivity
        |
        v
Host / WingRDP Display
  applies host sensitivity (currently x2)
        |
        v
RDP mouse delta
```

`pointer.move` is in W2IN pointer units: the relative delta an Input hands to
the host before host cursor sensitivity. It is not a physical pixel and not a
transport-specific unit.

## 18.3 Corrections made in W2In

- `docs/01-analysis.md`: removed the claim that the client doubles.
- `docs/04-protocol.md`: corrected the pointer unit text and the legacy mapping
  table to `dx`/`dy` unchanged.
- `docs/17-input-developer-guide.md` §17.7.1: corrected the chain and
  responsibility table.
- `sdk/w2in-sdk.d.ts`: documented that the SDK applies no device/transport
  scale.
- `LegacyTcpTransportTest`: added
  `pointerMoveDeltasArePassedThroughWithoutScaling`, covering
  `0,0`, `1,-1`, `-1,1`, `±2048`, and `1234,-567`.

`LegacyTcpTransport` was **not** changed. The test locks the existing
pass-through behaviour.

## 18.4 Compatibility

- W2In-Pads 0.2.1's factor 1.0 matches the current Runtime and transport.
- Packages that compensated for a nonexistent adapter doubling should remove
  that compensation and retest against Display.
- A future transport with a different host must not inherit WingRDP's
  sensitivity. The host applies its own cursor behaviour.
- VN/FX packages were not modified for this correction.

## 18.5 Verification

- `:transport-legacy:test` passes, including the new exact-delta test.
- No Release was published for this documentation/test change.
