# CW Practice

Personal Android app for practising Morse code (CW).

- **Key** – send on an on-screen straight key or iambic paddles (mode A or B). You hear a sidetone and the decoded letters appear on screen as you send, with the dits and dahs of the character you're keying shown live. The straight key learns your own dit and dah lengths and shows your speed.
- **Type** – type anything and it's shown as dits and dahs (plus "di-dah" sounds) and played as you type, character by character. Play all / stop / clear.
- **Listen** – copy practice: the app sends random letter groups, letters + numbers, everything, common ham words and Q-codes, or callsigns. Type what you heard; each character is marked right or wrong, with a running score.

Settings: keyer speed, playback speed with Farnsworth spacing, tone (300–1000 Hz), volume, swap paddles, keep screen on.

Physical keys work on the Key tab: `[` `,` `Z` or left Ctrl = dit, `]` `.` `X` or right Ctrl = dah (any of them for the straight key). The volume buttons can be the paddles too (setting).

## Build

GitHub Actions runs the unit tests and builds the APK on every push to `main`.
Download `CWPractice.apk` from the latest release. If a build fails, its log is pushed to the `ci-log` branch.

Code: `core/` is plain Kotlin (Morse table, Farnsworth timing, straight-key classifier, iambic keyer state machine, drills), all unit-tested. `audio/` is the low-latency sidetone and the keyer thread. `ui/` is Jetpack Compose.
