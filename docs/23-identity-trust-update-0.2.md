# 23. Identity, Trust, Storage and Update (0.2 normative candidates)

Status: **Proposal for W2IN 0.2. Not normative. Not implemented as new
requirements in 0.1.**

Update 2026-12-15: the W2IN 1.0 RC1 candidate incorporates the
identity/trust/storage/update requirements into
`spec/04-identity-permissions.md` §6.12–6.16. This document remains the
background rationale and is not itself normative.

This document separates:

1. **0.1 errata** already applied on the errata branch (documentation only).
2. **0.2 candidates** that would add normative requirements after approval.

The 0.1 errata does not add any MUST/SHOULD to the 0.1 specification.

## 23.1 0.1 errata (documentation only)

Applied on the errata branch:

- `docs/08` §8.4 now describes the actual reference origin subject
  (package ID + trust identity) and package-root serving.
- `docs/07` T15 no longer says same-ID unsigned installs share a namespace.
- `docs/14` §14.2 now says WebView origin deletion is requested, not verified.
- `docs/10` §10.2 no longer says update/rollback UX is unimplemented.
- `docs/19` §19.3 records Box icon display as implemented.

These are corrections of stale statements. They do not change runtime behavior.

## 23.2 Why 0.2 needs normative text

The 0.1 specification defines:

- package identity (`manifest.id`, `version`),
- self-asserted publisher/developer,
- integrity and optional signature,
- permission intersection,
- protocol range.

It does not normatively define:

- what a "trust identity" is,
- when storage may be shared or must be separated,
- what an update is versus a new install,
- when re-approval is required,
- what rollback guarantees,
- how migration works.

W2IN Box implements these (`docs/21`), but an independent runtime should not
have to reverse-engineer Android code to be interoperable.

## 23.3 Proposed concepts

```text
Package ID       logical identity, self-asserted (manifest.id)
Trust identity   signer public-key SHA-256 for signed packages,
                 or a persistent install identifier for unsigned packages
Storage principal package ID + trust identity
Content identity package SHA-256 (the .w2in bytes)
Version          SemVer of the package
Session          one running package in one runtime
```

These are separate. A package ID is not a trust identity. A signature is not a
storage key. A version is not a trust decision.

## 23.4 Proposed normative text (0.2 candidate)

### 23.4.1 Identity

```text
W2IN-TRUST-001 A runtime MUST treat package ID, trust identity and content
identity as separate concepts.

W2IN-TRUST-002 A package ID is self-asserted. A runtime MUST NOT use it alone
as an authentication or isolation boundary.

W2IN-TRUST-003 For a signed package, the trust identity is derived from the
signer public key. For an unsigned package, it is a persistent identifier
chosen for that install.
```

### 23.4.2 Storage isolation

```text
W2IN-STOR-001 A runtime MUST assign each package a storage principal derived
from the package ID and the trust identity.

W2IN-STOR-002 Two different trust identities MUST NOT share package-private
storage, even when their package IDs are equal.

W2IN-STOR-003 A normal update of the same trust identity MUST keep the storage
principal.

W2IN-STOR-004 Migration to another trust identity MUST require explicit user
approval, MUST write only into an empty target, and MUST keep the source.

W2IN-STOR-005 The concrete mechanism (Web Origin, storage partition, container,
filesystem namespace, ...) is implementation-defined. Conformance is checked
by behaviour, not by a hostname or hash formula.
```

### 23.4.3 Content serving

```text
W2IN-SERVE-001 The content root is the package root. entry and assets MAY be at
any safe relative path.

W2IN-SERVE-002 A runtime MUST NOT serve .w2in/, META-INF/, __w2in/ or runtime
metadata as package content.

W2IN-SERVE-003 A runtime MUST decode URL paths exactly once and reject
absolute paths, empty segments, "." and "..", backslash and NUL. It SHOULD
also reject ":" for portability.

W2IN-SERVE-004 The resolved canonical path MUST remain inside the content root.

W2IN-SERVE-005 Reserved-name matching SHOULD be case-insensitive for
portability.
```

### 23.4.4 Versions and updates

```text
W2IN-UPD-001 Version ordering uses SemVer precedence. Build metadata does not
affect order.

W2IN-UPD-002 A runtime MUST NOT silently replace the current version with a
lower version. A downgrade requires explicit approval.

W2IN-UPD-003 A runtime MUST keep the current version usable until the new
version is staged, verified and approved.

W2IN-UPD-004 Approval MUST be required again when the trust identity changes,
when a signature is added or removed, when permissions are added, or when the
package changes from signed to unsigned or the reverse.

W2IN-UPD-005 A package's saved data SHOULD be kept across a normal update of
the same trust identity. Cross-trust migration is a separate explicit decision.

W2IN-UPD-006 Rollback MUST be an explicit action. It MUST NOT guarantee saved
data compatibility.

W2IN-UPD-007 UI, dialogs, wording and list layout are implementation-defined.
```

## 23.5 Rationale

- **Isolation by trust identity** prevents a same-ID package with another signer,
  or an unsigned package, from reading an existing Input's storage. This is the
  `docs/14` §14.2 finding.
- **Package ID alone** is self-asserted and cannot be an authentication boundary.
- **Continuity for the same trust identity** keeps presets across normal updates.
- **Explicit migration** preserves the user's ability to reverse a wrong choice.
- **No UI requirements** keep the specification implementable by any runtime.

## 23.6 Compatibility

| Change | Impact |
| --- | --- |
| 0.1 errata | None; documentation only |
| 0.2 MUST for trust/storage | New normative requirement; W2IN Box already implements the main behavior |
| 0.2 MUST for update semantics | W2IN Box implements most; an independent runtime must implement or declare a scope |
| 0.2 MUST for content serving | Web runtime already does most; other runtimes must provide equivalent boundaries |
| UI requirements | None proposed; explicitly implementation-defined |

No existing package ID, signing key, storage namespace or Release is changed
by this proposal.

## 23.7 Open questions

1. Is the install identifier for unsigned packages opaque, or should the spec
   define its lifetime and format?
2. How does a runtime expose storage principals to a package (it should not)?
3. Is migration ever allowed across different package IDs? (Current Box: only
   the same logical Input.)
4. What happens when the old signer key is lost? (Explicit re-approval is the
   current model.)
5. Should the specification require an anti-rollback warning, or only forbid
   silent downgrade?
6. Should a runtime be allowed to delete saved data when uninstalling? (The Box
   asks the user.)
7. How do WebView localStorage / IndexedDB fit the storage model? They are
   origin-scoped and cannot be selectively migrated by the runtime.

## 23.8 Relationship to protocol 2

These requirements are mostly package/runtime semantics, not wire messages.
They do not require protocol 2. A manifest field or a new event could be added
later; that is a separate decision. See `docs/22-message-transfer-design.md` for
the protocol v1 extension vs v2 comparison.
