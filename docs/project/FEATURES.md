# Functional specification — nine modules

This is the complete local functional baseline for the nine project modules. These are target requirements, not implementation status. Business persistence is remote-only; missing APIs block those parts of the flow. Module IDs 0–8 are authoritative for this rule set.

## M0 — Auth and profile (P0)
- RegisterActivity: full name, email, password and confirmation, minimum 8 characters, inline errors; optional university/major/year. OTP/email activation follows API_CONTRACT.md.
- LoginActivity: email/password, show/hide, Remember Me (secure session), and strong biometric restoration when enabled. Biometric login decrypts the locally protected refresh token and rotates it through `/auth/refresh` before entering Main. Enter Main only with a valid session.
- ForgotPasswordActivity: email, resend OTP after 60 seconds, verification and new password. Never fake OTP.
- ProfileFragment and EditProfileActivity: avatar, full name, university/major, password change (old/new/confirmation), logout confirmation, explicit confirmation for account deletion.
- Acceptance: validation, loading/error, no cross-user access, no back navigation into protected screens after logout. See API_CONTRACT for missing endpoints.
- Backend boundary: the confirmed 6 December auth handoff adds registration/OTP, login, recovery, and JWT session endpoints to the Flask user CRUD baseline. `POST /users` is not account registration. Android integration and live Backend behavior require verification.

## M1 — Onboarding and entry flow
- WelcomeActivity shows two steps covering the Knowledge Map and flashcards. Skip and the final action complete onboarding and open login.
- Introduction at the bottom of Login replays both onboarding steps. Exiting the replay returns to the existing Login screen without updating the onboarding completion preference.
- On relaunch, check onboarding completion and restore an existing authenticated session before opening Main. Otherwise open Login.
- Verify first launch, skip, final action, rotation, back navigation and relaunch with and without a session.

## M2 — Dashboard and subjects (P0)
- MainActivity hosts Home, Subjects, Review and Profile. Home provides subject cards, scan actions, global search and an illustrative mini graph. Profile contains settings.
- Subject CRUD: required name, code, description, color; card shows name, lecture count, coverage, and gap count. Confirm deletion of related data.
- Subject detail: three tabs Uploaded Documents / Knowledge Graph / Diagnostic History.
- Acceptance: user-scoped data, empty state, validation, remote CRUD and explicit offline errors, metrics refresh after operations.

## M3 — Scan/digitization (P0)
- Camera via ActivityResultLauncher/FileProvider, gallery supports multiple images/pages; multipage PDF P3.
- Compress images and save locally; AI extracts text, headings, LaTeX, tables/diagrams/code, concepts and prerequisites as JSON with existingNodes.
- Review the saved extraction, resume it from Subjects, discard it explicitly or confirm it. Back leaves the draft available until expiry.
- Acceptance: cancellation/permission denial, network/blurry-image errors, retry, no image loss, no graph writes before confirmation.
- Backend boundary: current presign, extraction, graph commit/read/layout, and scan detail/delete routes are documented in `API_CONTRACT.md`. The server stores a PREVIEW until confirmation or expiry. The active preview accepts only scan_id on commit. The current review screen confirms the saved content without sending edits.

## M4 — Knowledge Graph (P0)
- GraphMerger links new and existing nodes using canonical keys within the same subject without duplicates.
- Canvas/WebView viewer, pan, pinch, recenter; GAP filter and title search.
- Heatmap: MASTERED green, FRAGILE yellow, GAP red, UNEXPLORED neutral. Node Inspector: summary, formula, prerequisites, related documents, quick diagnosis/recovery study.
- Acceptance: graph retrieval requires a contracted backend API, no prerequisite cycles, no mastery reset, working node detail and search. Preserve shared concepts when a source is removed.

## M5 — Diagnostic/root-cause (P1)
- Generate 3–5 questions after scan or for a selected branch, conceptual MCQ and SOCRATIC_OPEN, explain mistakes, trace prerequisites and probe.
- Save QuizAttempt, update score/status and coverage, retain history. Do not treat AI suspicions as confirmed root causes.
- Acceptance: diagnostic retrieval/grading requires a contracted backend API, correct user/node persistence, no guessed mastery thresholds.

## M6 — Study session and tutor (P1/P2)
- Group GAP/FRAGILE nodes with prerequisites first; SeekBar 10/15/20 minutes, default 15.
- Three steps: intuitive/analogy explanation, counterexamples, progressively challenging active recall.
- AI Tutor uses node/document/recent mistake context; mastery updates depend on reinforcement results, not clicking Finish.
- Acceptance: backend-managed session persistence once an endpoint exists, retry on API failure, no fabricated grading.
- Check the public Flask contract and Android repository coverage separately before implementing study or tutor actions.

## M7 — Progress and review (P2)
- After graph confirmation, follow the returned job_id only when PENDING. Each successful new concept can yield 1–5 independent cards. SKIPPED means this commit has no new nodes. See [API details](API_CONTRACT.md#automatic-cards-after-graph-commit).
- Support manual creation, preview and batch save, list by subject, node or job, detail, editing, suspension and deletion by card ID. Editing retains the schedule. Confirm permanent deletion because it also removes review events.
- Review currently shows a queue from `/reviews/due`. The target calendar uses the review overview, history and account reminder settings. Track client gaps in [Status](STATUS.md#flashcard-integration).
- Frequently missed concepts by subject, study streak, total study time; flashcard due selection through /reviews/due; concept due counts come from analytics.
- Export Markdown/PDF/flashcards P3. Use backend analytics, UTC streaks and flashcard SM-2 review results; do not implement duplicate client scheduling.

## M8 — Settings and utilities (P1/P2)
- System/light/dark theme, default duration 10/15/20, Vietnamese/English, onboarding guidance.
- Scheduled reminders, AI completion/due-node notifications; request permissions when necessary. Global search for subjects/documents/nodes.
- Storage usage, cache clearing, no offline database sync; backend backup/restore needs its own contract; FAQ/feedback/privacy/terms/version.
- Acceptance: persistent settings, durable data preserved during cache cleaning, user-scoped search, permission-aware reminders.
