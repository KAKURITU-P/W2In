# 16. Source provenance for the VN/FX parity work

> **注**: この表は 0.1.0 の移植で使用した供給アーカイブの記録である。
> 0.2.0 の忠実移植は GitHub のリポジトリを直接 clone して行い、VN は
> `V1.0.1-9-g968e1d9`、FX は `V1.0.1`、W2IN は `v0.1.0-beta.7` を参照した。
> 詳細は [`17-vn-fx-faithful-port.md`](17-vn-fx-faithful-port.md) を参照。

Status: Beta. These are the upstream sources used for the parity review.
The files were supplied as archives; they contain no `.git` directory.

| Project | Supplied source | APK version | Tag / commit | Archive SHA-256 |
| --- | --- | --- | --- | --- |
| WingRDPad-VN | `WingRDPad-VN-1.0.0.zip` | 1.0.0 (`versionCode=2`) | `V1.0.0` / `ceae98a9c1fdea0666b24d7518edce2679a67d22` | `d18e703d07d140eade47416a3fd29bea2cf54a415d7ede3b019bcde4a6f83739` |
| WingRDPad-FX | `WingRDPad-FX-1.0.1.zip` | 1.0.1 (`versionCode=3`) | `V1.0.1` / `4bc5e1a3995fdd71cb464af57825a8e0a2b3323b` | `8745d3cde9112f04fad50358a6fd31f0a23775d2d9ca38a848873b87aa31cf64` |

The tag-to-commit mapping was resolved through the public GitHub API on
2026-12-14. The supplied APKs were used only for version identification and
behaviour comparison; their code is not linked into W2IN.

Reference runtime:

- W2IN Box: `dev.w2in.reference`
- Legacy transport: `transport-legacy` (`legacy-tcp-v1`)
- Host reference: WingRDP Display (`com.wingrdp.main`), unmodified
