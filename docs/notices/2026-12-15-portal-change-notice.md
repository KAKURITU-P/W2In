# Portal Change Notice (2026-12-15)

To: W2IN Family Portal maintainers
From: W2IN specification maintenance
Subject: W2IN 1.0 RC1 public review and version labels

## 1. Summary

The W2IN 1.0 RC1 candidate is being prepared for public review. It is a
**specification** revision for existing semantics. It is not a W2IN Box
product release, and it is not the final 1.0.

- W2IN specification: 1.0 RC1 (candidate, under review)
- Package format `specVersion`: 0.1 (unchanged)
- Session protocol: 1 (unchanged)
- W2IN Box: v0.1.0-beta.9 (unchanged)
- W2In-Pads: v1.0.0 (independent)
- SWingRDP: v1.1.1 (independent)
- WingRDP: v1.5.0 (independent)

## 2. What changed

- Normative documents moved to `spec/` (`spec/01`–`04`). Old `docs/03`–`06`
  paths are redirects.
- New normative context: `spec/05-conformance.md`,
  `spec/06-compatibility.md`, `spec/07-web-environment.md`.
- Message-size, error, capability and required-field contracts are explicit.
- Trust identity, storage, update and rollback semantics are 1.0 normative
  candidates.
- WOSP remains a Draft.

## 3. Requested action

- Link to `spec/README.md` as the normative index.
- Label the specification as **"W2IN 1.0 RC1 (public review)"**, not final.
- Keep product versions separate from the specification version.
- Do not announce a 1.0 release, a new APK or a tag until the representative
  approves the final release.
- If the portal lists supported versions, show:
  - specification 1.0 RC1,
  - package format 0.1,
  - protocol 1,
  - each product's own version.

## 4. Notes

- WOSP adds no restrictions beyond Apache-2.0. Patent terms beyond Apache-2.0
  §3 are not promised. Legal items are listed in
  `docs/29-wosp-legal-review-checklist.md`.
- W2IN Family membership is not a condition of the specification.

No portal content is changed by this notice.
