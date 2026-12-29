# Project Code Rules / قواعد كتابة الكود

## Strict 800-Line File Limit / قاعدة الحد الأقصى 800 سطر

- **Hard limit:** Every `.kt` source file MUST stay at or below **800 lines** (`MAX_LINES = 800`).
- **القاعدة الإلزامية:** يُمنع أن يتجاوز أي ملف كود Kotlin (`.kt`) جديد **800 سطر**.
- **Automated enforcement:** Run `./gradlew :app:verifyMaxLineLimit`.
  - Fails immediately if any **new** `.kt` file exceeds `800` lines.
  - Fails immediately if any legacy file tracked in `config/max-line-limit-baseline.txt` grows beyond its recorded line count.
- **Ratchet policy:** When modifying a legacy file listed in `config/max-line-limit-baseline.txt`, split out cohesive components/helpers into smaller files (`<= 800` lines) and lower or remove its baseline entry. Never increase a baseline entry.

## Additional Engineering Rules / قواعد هندسية إضافية

- Avoid `!!` (non-null assertions); use safe calls (`?.`), Elvis (`?:`), or `let`.
- Keep all interactive Compose controls at `48.dp` minimum touch targets.
- Keep secrets and signing configuration out of source code and never expose debug diagnostics (`pkg`/`SHA-1`) in release builds.
- Always enforce authorization and ownership checks in `firestore.rules` and server-side workflows.
