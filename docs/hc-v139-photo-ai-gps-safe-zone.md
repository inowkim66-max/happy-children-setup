# Happy Children V1.3.9 — External AI photo quizzes + GPS safe-zone warnings

## Parent Android dashboard photo quiz
The Android parent ZIP V1.3.9 (not stored in this Pages repository) adds two dashboard actions, **📷 사진** and **🤖 AI**.
- Photo: camera full-resolution capture, optional gallery selection. Compact preview is separate from full-resolution image shared with external AI.
- AI: a modal offers ChatGPT, Claude, and Android sharing chooser. The app copies a schema-constrained prompt to clipboard and shares photo + text with Android ACTION_SEND. The third-party app must support those fields. The parent verifies the attachment and presses Send. **No AI API key or AI model is embedded.**
- Import: choose `questions.json` or a ZIP from Downloads; parent may select a directory with Android SAF and a **copy** is saved there, preserving the downloaded original. Existing quizbook picker previews questions and answers; parent then selects Save or Send to child.
- External app may not prefill both image and prompt. Clipboard fallback is intentional; do not claim automatic transmission.

## GPS geofence cloud schema
Migration `20261205103236_hc_safe_zone_alerts_20261205.sql`:
- `hc_safe_zones`: owner-managed center + 100-5000m radius, one per child device.
- `hc_safe_zone_state`: server-side deduplication/re-entry state.
- `hc_safe_zone_alerts`: durable boundary crossing records. Only family owner can select; only `seen_at` can be modified by parent.
- Server trigger on `location_updates`: ignore inaccurate/stale measurements, require **two** fresh, accuracy-adjusted outside points; only one alert per exit until re-entry.
- RLS enabled, anon access denied; new objects only, no existing data removed.
- Parent Android app currently polls for unread events every ~20s **while app process is active**, shows a yellow triangle in the child picker / dashboard and posts Android local notification if permitted.
- **This is NOT guaranteed killed-app background push.** Add FCM token registration + trusted Edge Function sender + Firebase credentials before promising instant background delivery. Never place Firebase service-account credentials or Supabase service_role in Android/public code.

## Validation
- Migrations applied on the connected Happy Children Supabase project.
- Server trigger transaction test: first 2 outside -> 1 event; continued outside -> no duplicates; re-entry and 2 more outside -> another event; transaction rolled back, no test data kept.
- Owner RLS write test rolled back.
- App ZIP CRC and AndroidManifest XML validated, **no APK build or physical device test**.
- Existing parent dashboard layout and quizbank entry points retained; small new controls added.
