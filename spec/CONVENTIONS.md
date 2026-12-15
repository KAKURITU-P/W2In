# W2IN Specification Conventions

Status: conventions for the W2IN specification. They do not add requirements by
themselves.

## 1. Document classes

Every specification artifact should state one class at the top.

| Class | Meaning | May contain requirements? |
| --- | --- | --- |
| **Normative** | Defines what an implementation must do to be conformant. | Yes |
| **Informative** | Explains, motivates or records. | No |
| **Implementation note** | Describes a particular runtime or product. | No |
| **Verification record** | Records what was tested, where and when. | No |
| **Proposal** | Future design, not implemented. | No |

If a document mixes classes, mark each section. A verification record does not
become normative because an implementation behaves that way.

## 2. Requirement keywords

The keywords **MUST**, **MUST NOT**, **SHOULD**, **SHOULD NOT**, **MAY** and
**OPTIONAL** are used as described in RFC 2119 and RFC 8174, and only when they
appear in capitals.

| Keyword | Meaning |
| --- | --- |
| MUST / REQUIRED | Absolute requirement. An implementation that does not do it is not conformant for the claimed scope. |
| MUST NOT | Absolute prohibition. |
| SHOULD / RECOMMENDED | There may be valid reasons to ignore it, but the implications must be understood and documented. |
| SHOULD NOT | There may be valid reasons to do it, but the implications must be understood and documented. |
| MAY / OPTIONAL | Truly optional. An implementation may choose, and a package must not assume it. |

Lower-case "must", "should" and "may" are ordinary English, not requirements.

## 3. Who a requirement applies to

State the subject explicitly:

- **Runtime** requirements: validation, permission enforcement, resource limits,
  session lifecycle, error reporting.
- **Package** requirements: manifest, entry, message use, graceful degradation.
- **Adapter / transport** requirements: mapping to a host protocol without
  breaking W2IN semantics.
- **SDK** requirements: only for the optional official SDK. A package that does
  not use it is not bound by it.
- **Host** requirements: only where the specification defines an abstract host
  service. Android specifics are not requirements.

A requirement with no subject is ambiguous and should be fixed.

## 4. Conformance scope

Conformance is scoped and honest:

- "implements W2IN 0.1 protocol 1, keyboard and pointer only"
- "supports W2IN packages but not `input.display-touch`"

An implementation must not claim a capability it does not implement. Passing a
test suite is not a safety certification. There is no W2IN certification
program.

## 5. Implementation-defined, reserved and undefined

- **Implementation-defined**: the specification sets a boundary or behaviour,
  but the exact mechanism is chosen by the implementation. Example: the concrete
  storage-isolation mechanism (Web Origin, partition, container).
- **Reserved**: a name or path that packages must not use; the runtime owns it.
  Example: `__w2in/`, `META-INF/`, `.w2in/`.
- **Undefined**: the specification does not define the result. Implementations
  should reject rather than guess, but packages must not rely on any outcome.

## 6. Marking examples, proposals and implementation notes

Use an explicit prefix or heading:

```text
Example (informative):
Proposal (not implemented):
Implementation note (W2IN Box):
Verification (device, date):
```

Do not put a proposal in a normative sentence. Do not present a reference
implementation limit as a W2IN limit.

## 7. Numbers and units

- Message sizes: UTF-8 bytes of the encoded JSON message.
- Payload sizes: UTF-8 bytes after decoding, unless stated otherwise.
- Text length: Unicode code points, not UTF-16 units.
- Time: milliseconds unless stated otherwise.
- Coordinates and deltas: integer W2IN pointer units.
- Version numbers: SemVer precedence; build metadata is ignored for ordering.

JSON Schema `maxLength` counts code points. It is not a byte limit. A schema
may express a necessary upper bound, but the runtime enforces the byte limit.

## 8. Requirement identifiers

Substantive requirements should be stable and citable. The recommended form is:

```text
W2IN-<AREA>-<NUMBER>
```

Examples: `W2IN-PKG-001`, `W2IN-PROTO-014`, `W2IN-SEC-003`.

The identifier is for reference and tests. It does not change the meaning of
the sentence. Existing documents may be migrated gradually.

## 9. Version independence

Keep these separate:

- W2IN specification revision (`specVersion` for the package format)
- Session protocol version (`protocolVersion`)
- Extension version
- SDK version
- Runtime version (for example W2IN Box)
- Individual Input version
- WOSP policy version

A product release does not automatically change the specification version, and
a specification revision does not require every product to release.

## 10. Changes to normative text

- An **erratum** fixes a mistake without changing intended behaviour.
- A **clarification** makes the existing meaning explicit.
- An **addition** adds a requirement. It needs a version decision and a
  compatibility assessment.
- A **breaking change** changes an existing requirement or message meaning. It
  needs a protocol or specification version change and a migration note.

Record the classification in `docs/CHANGELOG.md` or the specification revision
history.

## 11. Normative priority and conflicts

When artifacts disagree, use this order:

1. Normative specification text under `spec/`.
2. JSON Schema and protocol definitions.
3. Conformance vectors.
4. SDK and type definitions.
5. Reference implementation.
6. Implementation notes and informative documents.

Rules:

- Informative documents never create a requirement.
- An implementation never overrides the specification.
- If the Schema is stricter for a reason not stated in the text, either fix the
  Schema or document the non-expressible condition. Do not silently change the
  normative text.
- If two normative statements conflict, the more specific statement (narrower
  subject) prevails for that subject; the general statement applies elsewhere.
  Record and fix the conflict in the same revision.
- A newer specification revision prevails over an older revision of the same
  artifact. The older revision remains as history.
- A package that claims `specVersion 0.1` is governed by the 0.1 normative set.
  A 1.0 requirement is not applied retroactively.
- If ambiguity remains, choose the interpretation that does not widen package
  access (least authority), but do not invent a requirement.
- Record the decision and the evidence in `docs/CHANGELOG.md` or the revision
  history.
