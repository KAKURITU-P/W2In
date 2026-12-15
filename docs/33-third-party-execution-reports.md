# 33. Third-party Input Execution Reports

Status: **Informative record.** This is not a conformance result and not an
endorsement.

## 33.1 Why this exists

"An Input ran on a device" and "the Input was systematically tested for W2IN
conformance" are different claims. This document records execution instances
separately from conformance verification.

Terms:

- **Execution instance**: someone reports running the Input on a device.
- **Conformance verification**: a defined test suite, profile and result
  table against the specification.
- **Official Input**: an Input distributed by the project's official Input
  repository. Official status is not a conformance certification either.

## 33.2 Reports

| Input | Report | Reporter | Date | Device / runtime | Details | Conformance |
| --- | --- | --- | --- | --- | --- | --- |
| Godan | Runs on a device | Godan developer | Not recorded | Not recorded | Not recorded | Not systematically verified |

The Godan report is an execution instance only. Input types, gestures, device,
runtime version and test conditions are not recorded in this repository, so
they are not inferred.

## 33.2.1 What the Godan report does not show

- It does not show that every W2IN requirement is met.
- It does not show that the Input is safe or trustworthy.
- It does not show that its Back/flick behavior is correct. The gesture
  conflict is a known issue recorded in the Wiki and in
  `docs/32-back-navigation-research-backlog.md`.
- It does not make Godan an official Input.

## 33.3 Adding a report

Record:

- Input name and version,
- reporter (developer, user, representative) and whether it is independent,
- date,
- device, Android/WebView or other runtime version, if known,
- what was observed (input, storage, document, update, ...),
- evidence (log, screenshot) if available,
- conformance status: not run / partial / tested with the suite.

Do not fill unknown fields with guesses. "Not recorded" is a valid entry.

## 33.4 Relationship to official Inputs

Official W2IN VN/FX are developed and distributed by W2In-Pads. Their
acceptance is recorded separately (`docs/28` §28.7). Official status does not
mean full conformance.

## 33.5 Related

- `spec/08-reference-implementation-status.md`
- `docs/28-1.0-compatibility-evaluation.md`
- `spec/05-conformance.md`
