# 31. Device Verification Checklist (for the Representative)

Status: **Checklist. Not a result.** Nothing here is verified until it is checked
on a device and the evidence is attached.

Rules:

- An unchecked item is **not verified**, not a pass.
- A failure is a GAP unless it is explicitly declared as a limitation in the
  release notes.
- Record the device, Android version, WebView version, W2IN Box version and
  package SHA-256 for every run.
- Do not average device differences away. Record each device.
- This checklist does not approve W2IN 1.0, WOSP or a W2IN Box Stable release.

2026-12-15: the representative reported that basic operation of W2IN Box
v1.0.0-rc.1 was good on a device. That is a general confirmation, not an
individual check of the items below. Unchecked items remain unverified.

## 31.1 Environment

| Item | Value |
| --- | --- |
| Date | |
| Device / model | |
| Android version / API | |
| WebView / Chrome version | |
| W2IN Box version / versionCode | |
| APK SHA-256 | |
| Test package(s) and SHA-256 | |

## 31.2 A. Import and approval

- [ ] Import `device-check.w2in` (unsigned): the consent screen says unsigned.
- [ ] The package name, ID, version and icon are shown.
- [ ] Required permission is locked; optional permissions are unchecked by default.
- [ ] Cancel grants nothing and starts nothing.
- [ ] Approve `storage.private`; the Input opens.
- [ ] A second import of the same bytes does not create a duplicate.

Evidence: consent screenshots, package hash.

## 31.3 B. Storage limits

Use the device-check buttons.

- [ ] Small round-trip: value unchanged.
- [ ] ASCII 16000 bytes: accepted.
- [ ] ASCII 20000 bytes: rejected (`message_too_large`).
- [ ] Japanese 5000 chars: accepted (about 15 KiB UTF-8).
- [ ] Japanese 6000 chars: rejected (about 18 KiB UTF-8).
- [ ] requestId 256: ack ok; async ack keeps the same ID.
- [ ] requestId 257: `invalid_request_id`.
- [ ] `session.ready.limits` shows `maxMessageBytes` and the payload maxima.
- [ ] No value is silently truncated.

Evidence: results panel screenshot, log.

## 31.4 C. Document limits

- [ ] Open a small UTF-8 file: text and size are shown.
- [ ] Open a file near 256 KiB: accepted or a documented limit.
- [ ] Open a file over 256 KiB: rejected without partial text.
- [ ] Save 16000 bytes: picker opens and the file is written.
- [ ] Save 20000 bytes: rejected before the picker.
- [ ] Cancel open/save: reported as cancelled, not a crash.
- [ ] Revoke `storage.document` while the picker is open: the result is discarded
      (`STALE_REQUEST`) and the file is not read or written.

Evidence: screenshots, file hashes.

## 31.5 D. Host APIs

- [ ] Haptic: ack or `NOT_SUPPORTED` recorded.
- [ ] Clipboard write: text appears in another app.
- [ ] Share: the standard UI opens with the text and subject.
- [ ] Background the app during a haptic/clipboard/share operation: no crash,
      no unauthorized operation.

Evidence: screenshots, logs.

## 31.6 E. Update, rollback and trust change

Prepare two versions of a test package and a second signer.

- [ ] Same signer, higher version: update; storage and presets are kept.
- [ ] Same version, different bytes: reinstall classification, no silent switch.
- [ ] Lower version: downgrade warning and explicit approval.
- [ ] Different signer: trust change, not a normal update. Origin/storage are not
      inherited; the old Input stays installed.
- [ ] Signature removed: trust change and re-approval.
- [ ] Unsigned to signed: trust change and re-approval.
- [ ] Saved-data migration: separate approval, empty target only, source kept.
- [ ] Kill the app during commit: on restart the journal completes or rolls back.
- [ ] Rollback to a retained version: explicit, and saved-data compatibility is
      not promised.
- [ ] Delete the current version: a retained version is not automatically promoted.
- [ ] Uninstall vs retained-version deletion are distinct.

Evidence: screenshots of each consent state, logs, before/after storage.

## 31.7 F. Storage and origin isolation

- [ ] Same package ID, different signers: different storage and origin.
- [ ] Unsigned install A vs install B: different storage and origin.
- [ ] Same signer update: same storage namespace.
- [ ] Legacy ID-only data: migration dialog; source is kept.
- [ ] Delete an Input with "remove settings": origin deletion is requested; the
      log says requested, not necessarily completed.
- [ ] WebView localStorage does not cross origins.

Evidence: logs, origin strings, storage values.

## 31.8 G. Permission management

- [ ] Revoke an input permission while a key/button is held: the held input is released.
- [ ] Revoke `storage.private`: storage calls are denied, the session continues.
- [ ] Grant an optional permission during the session: it becomes effective.
- [ ] Denied optional permission: the Input still runs.
- [ ] Permission errors do not end the session or the RDP connection.

Evidence: logs, `input.released` events.

## 31.9 H. Web execution environment

Open `conformance/web-environment/feature-probe.html` in the target environment.

- [ ] All required items pass.
- [ ] Optional items are recorded (pass or fail).
- [ ] Record the engine version.

Evidence: probe screenshot, `window.__results`.

## 31.10 I. Network isolation

- [ ] External fetch blocked.
- [ ] Loopback fetch blocked.
- [ ] WebSocket blocked.
- [ ] External image/font blocked.
- [ ] `file://` and `content://` navigation blocked.
- [ ] No package content reads another package's files.

Evidence: logs, screenshots.

## 31.11 J. Existing 0.1 Input compatibility

- [ ] W2In-Pads VN 1.0.0 imports and runs.
- [ ] W2In-Pads FX 1.0.0 imports and runs.
- [ ] Existing presets load and save.
- [ ] Repository `dist/sample.w2in` imports and runs.
- [ ] An unsigned package can be installed only with explicit approval.
- [ ] A bad signature is rejected.
- [ ] An undeclared permission is rejected.

Evidence: package hashes, logs, screenshots.

## 31.12 K. RDP input path

> 2026-12-15: the representative reported that final RDP input injection works.
> Input types, device, host and conditions were not recorded. The reproducible
> test below remains unchecked.

- [ ] WingRDP Display is connected.
- [ ] Key down/up reaches Display's input handler.
- [ ] Pointer move/button/wheel reaches Display.
- [ ] Held input is released on disconnect/stop.
- [ ] Reproducible final RDP injection test on a dedicated host (not the development PC).

Evidence: Display log, W2IN log.

## 31.13 Result summary

| Area | Pass | Fail | Not run | Notes |
| --- | --- | --- | --- | --- |
| A Import | | | | |
| B Storage | | | | |
| C Document | | | | |
| D Host APIs | | | | |
| E Update | | | | |
| F Isolation | | | | |
| G Permissions | | | | |
| H Web environment | | | | |
| I Network | | | | |
| J 0.1 Inputs | | | | |
| K RDP path | | | | |

A release candidate is not Stable until every row is pass or has an approved,
documented limitation.
