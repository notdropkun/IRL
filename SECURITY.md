# Security Policy

## Supported Versions

| Version | Supported |
| --- | --- |
| `1.0.x` (`consumer` flavor, `com.irl.app`) | Yes |
| Earlier pre-release / personal builds | No |

## Reporting a Vulnerability

Please **do not** open a public GitHub issue for security vulnerabilities.

Report vulnerabilities privately through GitHub's **Security Advisories** tab:
`https://github.com/notdropkun/IRL/security/advisories/new`

Include:
- Affected version and build flavor (`consumer` or `creator`)
- Android version and device model
- Clear steps to reproduce and expected vs. actual behavior
- Proof of concept or relevant log output (remove any personal data first)

## Response Timeline

- **Acknowledgement:** within 3 business days
- **Initial triage:** within 7 business days
- **Fix & disclosure:** coordinated with the reporter once a verified patch is ready

## Security Model

- IRL is **offline-first**. `FOREGROUND_SERVICE` is removed in the manifest; the only network permission is `INTERNET`, used solely by the optional, user-initiated update check in **Settings → About**.
- All user data stays locally on-device in Room and DataStore with `android:allowBackup="false"`.
- The public `consumer` flavor excludes all `app/src/creator/` development tools at compile time (verified by R8 mapping checks).
- Release signing keys and passwords are never stored in this repository.
- Official release APKs are signed with the release certificate SHA-256:
  `9ca6323e4a57d7b052c3a1a425f4024f9fe155682d34ad9940a41f06c3ceae66`
