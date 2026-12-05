# Happy Children V1.3.10: YouTube Shorts & forbidden search terms

Status: Supabase schema applied to connected Happy Children project. Android parent/child source ZIP built separately, not auto-deployed by this repository. No APK or device verification yet.

New protected, per-device data:
- `hc_content_filters`: two independently configurable switches (Shorts and forbidden search terms), selected apps (YouTube, Chrome, Google), up to 100 words, timestamp.
- `hc_content_filter_events`: records only reason and *matched rule*, never the full search text or screen contents.

Parent dashboard has an add-only new card in the DASHBOARD tab. Existing controls and styles stay in place. Parent account saves settings via the existing Supabase authentication + RLS. Child Android uses an **optional** accessibility service restricted to YouTube, Chrome, Google and Samsung Browser, updates a last-known local policy about once per 60 seconds. The service attempts system BACK when a Shorts playback UI marker or a banned word in a search text field is detected. No broad password fields or other app data are read or uploaded.

**Necessary user step:** On the child's phone, after PIN-authorized parent dashboard, choose the accessibility settings shortcut, manually grant Happy Children Search Protection, and return. Android does not allow remote accessibility permissions to be granted.

**Limits:** Third-party accessibility hierarchies and Android versions may differ. Some Shorts/search screens cannot be detected; the protection is best-effort, not total enforcement. Background push for blocks is NOT implemented; the parent card can request latest event counts. The app has NO AI/API integration for this feature.

**Test checklist:** owner saves settings, child fetches new rules within ~1 min, ban a non-sensitive test keyword in supported search boxes, view block event count from parent dashboard, check ordinary YouTube video stays playable, disable rules, revoke accessibility in settings. Build and physical Android checks pending.

Do not install or leak `service_role` / secret keys in a client or in this Pages repository. The DB migration is meant to be applied once; do not rerun against a project already migrated.
