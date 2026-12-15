# `spec/` Migration Plan

Status: plan only. No normative document has been moved yet.

## 1. Goal

Separate the normative W2IN specification from reference-implementation notes,
verification records and proposals, without:

- duplicating normative text,
- breaking existing links,
- changing any requirement or compatibility rule.

## 2. Current structure

```text
docs/03-spec.md                 normative overview
docs/04-protocol.md             normative protocol
docs/05-package-format.md       normative package format
docs/06-auth-permissions.md     normative identity and permissions
schemas/*.json                  normative machine-readable definitions
sdk/w2in-sdk.d.ts              public API surface of the optional SDK
docs/07..21                    informative records, implementation notes, proposals
spec/                          this scaffold (index, conventions, migration plan)
```

## 3. Target structure

```text
spec/
  README.md                    normative index
  CONVENTIONS.md               wording and document classes
  MIGRATION.md                 this plan
  01-overview.md               from docs/03
  02-protocol.md               from docs/04
  03-package-format.md         from docs/05
  04-identity-permissions.md   from docs/06
  proposals/
    0.2-message-transfer.md    from docs/22 (informative proposal)
    0.2-identity-trust.md      from docs/23 (informative proposal)
  0.1-errata.md                revision history
```

`schemas/` and `sdk/` stay where they are. They are referenced by path and are
part of the normative set.

## 4. Rules

1. **One source per requirement.** Do not keep a full copy in both `docs/` and
   `spec/`.
2. **Redirect, do not duplicate.** When a file moves, leave a short note in the
   old location:
   `This document moved to ../spec/02-protocol.md. The old path is kept as a redirect.`
3. **Preserve history.** `docs/` keeps verification records, release notes and
   design history. Do not delete them.
4. **No silent requirement changes.** A move is a path change only. If a
   sentence changes meaning, classify it as erratum, clarification, addition or
   breaking change and record it.
5. **Update links.** Every relative link in Markdown and every reference in the
   wiki/notices must be checked after the move.
6. **Keep the index current.** `spec/README.md` is the only index of normative
   artifacts.

## 5. Steps

- [ ] Freeze this plan.
- [ ] Move `docs/03-spec.md` → `spec/01-overview.md`; leave a redirect.
- [ ] Move `docs/04-protocol.md` → `spec/02-protocol.md`; leave a redirect.
- [ ] Move `docs/05-package-format.md` → `spec/03-package-format.md`; leave a redirect.
- [ ] Move `docs/06-auth-permissions.md` → `spec/04-identity-permissions.md`;
      leave a redirect.
- [ ] Update `spec/README.md` paths.
- [ ] Update links in `README.md`, `docs/17`, `docs/19`, `docs/20`, `WOSP.md`.
- [ ] Run the link check.
- [ ] Confirm no normative text exists in two places.
- [ ] Publish the migration as a documentation revision (no package or protocol
      version change).

## 6. Acceptance criteria

- Every old path resolves to a redirect note.
- The link check passes.
- `spec/README.md` lists exactly one source per normative artifact.
- `git diff` contains no semantic change to MUST/SHOULD/MAY requirements.
- No new compatibility requirement is introduced by the move.
