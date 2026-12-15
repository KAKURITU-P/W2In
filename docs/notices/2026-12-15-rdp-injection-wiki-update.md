# Wiki Update Notice: RDP Final Input Injection (2026-12-15)

To: W2IN Wiki maintainers
From: W2IN specification maintenance
Subject: Representative confirmation of final RDP input injection

## 1. What was reported

The representative confirmed on a device that final input injection from
W2IN Box into an RDP session works.

Recorded facts:

- Date: 2026-12-15.
- Result: final input injection works.
- Input types: **not recorded**.
- Device: **not recorded**.
- RDP host / server: **not recorded**.
- Test conditions: **not recorded**.

Do not infer or fill in these details.

## 2. Pages that state "unverified" (JA/EN)

Update the statement, but keep the distinction between "confirmed by the
representative" and "independently verified":

- `Home` / `Home-EN` (status table)
- `W2IN-Box` / `W2IN-Box-EN` §6, §7, §10
- `Runtime-Security` / `Runtime-Security-EN` §11
- `Troubleshooting` / `Troubleshooting-EN` (final-injection note)
- `FAQ` / `FAQ-EN` (final RDP injection question)
- `What-is-W2IN` / `What-is-W2IN-EN` (what is unverified)

## 3. Suggested wording

Japanese:

> 実 RDP セッションへの最終入力注入は、代表による実機確認（2026-12-15）で
> 動作を確認済みです。入力種別・端末・RDP ホスト等の詳細は記録されていません。

English:

> Final input injection into a real RDP session was confirmed working by the
> representative on a device (2026-12-15). Input types, device, RDP host and
> test conditions were not recorded.

Keep the other unverified items. Do not write "fully verified" or "fully
conformant".

## 4. Product and specification status

- W2IN Box v1.0.0 is the Latest product Release:
  https://github.com/KAKURITU-P/W2In/releases/tag/v1.0.0
- W2IN specification 1.0 RC2 is under public review; it is not formally adopted.
- WOSP remains a Draft.

The product release and the specification status are separate.

## 5. Related records

- `spec/08-reference-implementation-status.md`
- `docs/28-1.0-compatibility-evaluation.md`
- `docs/31-device-verification-checklist.md`
