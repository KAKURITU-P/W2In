# W2IN Compatibility and Versioning

Status: **1.0 RC1 candidate. Normative for the 1.x compatibility promise; not
yet adopted.** See `spec/CONVENTIONS.md`.

## 1. Independent version axes

These are separate:

| Axis | Meaning | Example at 1.0 |
| --- | --- | --- |
| W2IN specification | The normative specification revision | 1.0 |
| Package format `specVersion` | The `.w2in` manifest/package format | 0.1 |
| Session protocol `protocolVersion` | Wire message compatibility | 1 |
| Extension version | A capability or namespace | none at 1.0 |
| SDK version | The optional official SDK | 0.x |
| Runtime version | W2IN Box or another runtime | product line |
| Input version | An individual package | product line |
| WOSP version | Operating policy | Draft until approved |

A product version does not imply a specification version. A specification
version does not require every product to release.

## 2. W2IN 1.0 with package format 0.1

W2IN 1.0 MAY use package format `specVersion` 0.1 and protocol 1.

- Existing 0.1 packages keep working.
- Old 0.1 runtimes keep accepting packages that use only 0.1 features.
- A 1.x runtime accepts `specVersion` `0.1` and `0.1.x`.
- A package that uses only 0.1 features SHOULD declare `0.1` and
  `protocol: {min:1,max:1}` so it runs on both 0.1 and 1.x runtimes.
- A future package format version needs its own compatibility plan. It is not
  implied by W2IN 1.0.

## 3. What 1.x guarantees

A 1.x runtime:

- MUST accept 0.1 packages at the format/compatibility level (see §4).
- MUST keep the meaning of protocol v1 messages defined at 1.0.
- MUST NOT remove a permission identifier in 1.x. Deprecate first.
- MUST reject unknown messages, but MAY add capability-gated messages.
- MUST keep the security boundary: no raw RDP, network, filesystem or Android
  input APIs to packages.
- MUST keep the package format it claims to support.

A 1.x specification:

- MUST NOT change an existing MUST into its opposite without a major version.
- SHOULD add optional capabilities rather than mandatory ones.
- MUST document deprecations and migrations.

## 4. Meaning of "accepts 0.1 packages"

Format/compatibility acceptance means the package can be read, validated and
offered for approval. It does not override:

- signature verification (an invalid signature is rejected),
- permission declaration and approval (undeclared or unapproved operations
  are rejected),
- user consent (a package does not run without approval),
- size, path, range and integrity limits,
- host API availability (`NOT_SUPPORTED` where the host cannot do it).

"0.1 package" is not a trust reason and does not bypass the permission model.

## 5. Additive changes

An additive change is allowed in 1.x if:

- it is optional or capability-gated,
- an old package that does not use it still works,
- an old runtime that does not support it rejects it safely,
- the package feature-detects before use,
- the change is documented with a capability name.

Examples: a new optional message, a new host API, a new manifest field that
runtimes ignore if unknown.

A package MUST NOT send a new message to a runtime that did not advertise the
capability.

## 6. Breaking changes

A new major specification or protocol version is required for:

- changing the meaning of an existing message,
- removing a message or permission,
- making an optional field required in a way that breaks old packages,
- changing the package format incompatibly,
- changing the security boundary in a way that invalidates old packages.

During 0.x, breaking changes are allowed with documentation. At 1.0 and later,
they require a major version and a migration note.

## 7. Deprecation

- A deprecated feature is documented as deprecated but remains available for
  the 1.x line.
- Removal happens only in a new major version.
- Deprecation notices state the replacement and the earliest removal.
- A runtime SHOULD warn developers but MUST NOT silently change behavior.

## 8. Compatibility claims

Use the grammar in `spec/05-conformance.md`:

> "W2IN 1.0 runtime, protocol 1, keyboard and pointer, legacy TCP adapter."

Do not say "W2IN compatible" without a version and scope. Do not say "certified".
Do not imply endorsement.

## 9. What compatibility does not cover

- Every device, WebView vendor or OS version.
- Every optional capability.
- Signature trust beyond TOFU / explicit approval.
- RDP session security.
- Freedom from third-party patents.
- A particular distribution channel or store.

## 10. Migration and rollback

- Package updates follow `spec/04-identity-permissions.md` §6.13.
- A trust identity change is not a normal update.
- Rollback is explicit and does not guarantee saved-data compatibility.
- A runtime must keep the old version until the new one is approved.
- A failed migration keeps the source data.

## 11. Release traceability

A public release records the tag, tag commit, source commit used for the APK,
APK SHA-256, signing certificate and release URL. See
`docs/25-release-traceability.md`.

If published APK content must change, publish a new version. An in-place
replacement requires explicit approval and a recorded reason, old hash and new
hash.
