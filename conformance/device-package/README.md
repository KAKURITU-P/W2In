# W2IN Device Check Package

Status: test Input. **Not an official Input.** Unsigned when built without a key.

This package exercises the W2IN limits and host APIs on a device. It does not
send keyboard or pointer input and does not access the network.

## Build

```powershell
.\gradlew.bat :tools:run --args="build conformance/device-package <output-dir>\device-check.w2in"
```

With a development key:

```powershell
.\gradlew.bat :tools:run --args="build conformance/device-package <output-dir>\device-check.w2in --key tools/keys/dev.w2in.reference.private --key-id dev.w2in.reference"
```

The source manifest has no `integrity`; the build tool writes it.

## Install

1. Open W2IN Box management.
2. Choose **Import .w2in** and select `device-check.w2in`.
3. Review the consent screen. The package is unsigned unless you signed it.
4. Approve `storage.private` (required) and the optional permissions you want
   to test.
5. Open the Input and tap the buttons.

## Expected results

| Button | PASS means |
| --- | --- |
| Small round-trip | Value read back unchanged |
| ASCII 16000 bytes | Accepted and saved (about 16.1 KiB with the envelope) |
| ASCII 20000 bytes | Rejected (`message_too_large`) |
| Japanese 5000 chars | Accepted (about 15 KiB UTF-8) |
| Japanese 6000 chars | Rejected (about 18 KiB UTF-8) |
| requestId 256 | Ack `ok:true`; the async ack keeps the same ID |
| requestId 257 | Ack `ok:false` with `detail:"invalid_request_id"` |
| Open a document | Shows the byte size; cancel is reported as cancelled |
| Save 16000 bytes | Picker opens and the file is written |
| Save 20000 bytes | Rejected before the picker (`message_too_large`) |
| Haptic / clipboard / share | Ack recorded. `NOT_SUPPORTED` is acceptable on a device without the feature |

A FAIL for an over-limit case means the limit was **not** enforced. A FAIL for
an under-limit case means the implementation rejected something it should
accept.

## Notes

- Results are not a security certification.
- Record the device, Android version, WebView version, W2IN Box version and
  package SHA-256.
- The document tests need a user tap; they are not run automatically.
- The package does not test updates, storage isolation across trust changes or
  permission revocation. Those need several package versions and the Box UI;
  see `docs/31-device-verification-checklist.md`.
