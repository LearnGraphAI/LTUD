# Security, authentication, APIs, and system permissions

This file defines the local security and permission rules.

## Backend authentication and transport
- The confirmed Backend auth handoff in `docs/project/API_CONTRACT.md` specifies ten auth/OTP/JWT endpoints. Attach the access token only to protected requests and the refresh token only to refresh; never wire auth UI to user CRUD as a substitute.
- Handle auth, OTP, refresh, logout, and session state per the exact contract. A compiled client alone does not prove Backend reachability, OTP delivery, or secured sessions.
- The current emulator base URL is local-development HTTP. Keep it confined to local development. Before production or exposure beyond the development network, use HTTPS and normal certificate validation; never disable TLS checks or enable unrestricted cleartext traffic.
- If Android's cleartext policy blocks the local development URL, allow only the necessary development host in debug configuration. Do not enable cleartext globally for release builds.
- Keep the base URL in one central environment configuration. Never hardcode hosts per endpoint. Device builds use the Backend computer's reachable IP, configured centrally; do not commit a developer-specific LAN address as a shared setting.
- Use finite connection/read/write timeouts where supported. Retry only bounded, contract-safe operations; do not automatically retry POST/PATCH/DELETE when idempotency and duplicate-write behavior are unspecified. Preserve HTTP status and machine-readable response `code`; never branch on `message`.
- Do not log authorization headers, passwords, OTPs, selected slide images, or personal prompts. Never commit local.properties, keys, tokens, or signing secrets.
- No current Gemini/AI Backend endpoint is defined. Never ship Gemini keys in the APK; do not call direct Gemini or claim AI output is Backend data without an approved contract and credential design.

## Authentication and secrets
- Store current access/refresh tokens using the existing Android Keystore-backed protection. Do not add an outdated dependency automatically.
- Refresh eligible protected requests at most once for `TOKEN_EXPIRED`; prevent loops. Clear on definitive revocation, but preserve the session on transient transport failure.
- Strong biometric login uses AndroidX BiometricPrompt with a CryptoObject to unwrap a Keystore protected vault key. Enabling biometric login removes the ordinary persisted token pair atomically. A locked vault does not expose a session to routing or protected requests. The refresh token is rotated with `/auth/refresh` before activation, and each later rotation replaces the vault ciphertext. Explicit logout and account replacement clear biometric credentials.
- Guest selection is a local entry preference. Managed guest profiles use the encrypted device-held `X-Guest-Token` credential described in `API_CONTRACT.md`; guest-to-account migration needs an approved ownership/merge policy.
- For APIs not implemented by Backend, use clearly labeled fakes only in tests/debug; never present them as live service results.

## Permissions / FileProvider
- Request permissions only when needed; check API level (current min 24). INTERNET is a normal permission.
- Prefer Photo Picker/SAF or ActivityResultContracts for image selection; avoid broad storage permission. Request CAMERA only for APIs that require it; external camera uses FileProvider/contracts according to configuration.
- For direct media access, use Android-version-specific permissions and handle limited photo selection. Request POST_NOTIFICATIONS on API 33+ when reminders are enabled.
- Handle denial, cancellation, and permanent denial without crashes. FileProvider is not exported, grants temporary URIs, and exposes only minimal paths, never the entire file root.

## AI, WebView, and privacy
- Treat scan/LLM content as untrusted data; validate JSON/schema and ownership. Do not execute AI-suggested code, commands, or URLs.
- Render Markdown/LaTeX in WebView using local assets and sanitized HTML/JS; restrict navigation, broad file access, and JS interfaces. Enable JS only when rendering requires it; expose minimal bridges only to trusted content.
- Do not upload personal photos/documents beyond the user-selected task. Minimize payload data and show errors when offline.
