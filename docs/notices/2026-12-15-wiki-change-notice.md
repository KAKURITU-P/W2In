# Wiki Change Notice (2026-12-15)

To: W2IN Wiki maintainers
From: W2IN specification maintenance
Subject: Corrections after the 2026-12-15 specification audit

The W2IN specification errata branch `docs/0.1-errata-spec-reorg` and the RC1
preparation branch `spec/1.0-rc1-prep` are prepared but not merged. This notice
lists the Wiki pages affected. Do not treat the branches as approved until the
representative confirms them.

The normative documents moved from `docs/03`–`06` to `spec/01`–`04`. The old
`docs/` paths remain redirects, so existing Wiki links still resolve; update
them to `spec/` when convenient.

## 1. Correct now (factual errors)

These are wrong at the current Wiki revision and do not depend on any pending
specification decision.

| Page (JA/EN) | Section | Problem | Correction |
| --- | --- | --- | --- |
| `SDK-Reference` / `SDK-Reference-EN` | §3 Events | Says the `capabilities` event is not declared in `.d.ts` | It is declared: `sdk/w2in-sdk.d.ts:193` (`W2inEvents`) and `:211` (getter). Describe it as an SDK-level event derived from `session.ready.capabilities`, not a wire message |
| `Runtime-Conformance` / `Runtime-Conformance-EN` | §8 Known divergences | Same false statement | Remove the item or mark it corrected |
| `SDK-Reference` | §14 API summary | Japanese text is corrupted to `?` | Restore the Japanese text from the source or translate the English table |

The `capabilities` event needs no SDK or protocol change. It is emitted on
`session.ready` and replayed for late subscribers.

## 2. Update after the errata branch is approved and merged

| Page (JA/EN) | Section | Reason |
| --- | --- | --- |
| `Protocol` / `-EN` | §1, §8 | Effective message limits and direction are now documented in `docs/04` §4.9 |
| `Lifecycle-and-Storage` / `-EN` | §3 | The 64 KiB value limit is a payload cap, not a promise that one 16 KiB message can carry it |
| `SDK-Reference` / `-EN` | §7, §12 | Same size note |
| `Runtime-Security` / `-EN` | §4 T8, §5, §7 | Message-size direction; `docs/08` origin correction |
| `Updates-and-Versions` / `-EN` | §9 | `docs/10` now agrees that update/rollback is implemented (device verification still limited) |
| `Package-Format` / `-EN` | §6 | `docs/19` now records Box icon display as implemented; device verification remains limited |
| `SDK-Reference` / `-EN` | §1 | The SDK URL comment will be corrected to the relative `/__w2in/sdk.js` |
| `Troubleshooting` / `-EN` | §1 | Keep the existing empty-integrity entry; the development templates no longer contain it |
| `Resources-and-Licenses` / `-EN` | §5 | WOSP remains Draft; improvement proposal added, no adoption |

## 3. No change needed

- `W2IN-Box` §2 already states that beta.9 and later do not bundle a sample
  `.w2in`.
- `Troubleshooting` §1 already explains the empty-integrity template case.

## 4. References

- Audit: `W2IN-AUDIT-2026-12-15/01-audit-report.md` (local audit material)
- Detailed Wiki table: `W2IN-AUDIT-2026-12-15/04-wiki-change-notice.md`
- Specification index: `spec/README.md`
- WOSP proposal: `docs/24-wosp-improvement-proposal.md`

No Wiki page was edited by this work.
