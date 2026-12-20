# Contributing to TIDE

Thank you for helping improve TIDE.

1. Fork the repository and create a branch from `main`.
2. Keep changes focused and preserve the offline-first architecture and Soft Pixel design rules documented in [DESIGN.md](DESIGN.md).
3. Never commit `local.properties`, keystores, tokens, or real credentials.
4. Make sure unit tests and the debug build pass before opening a pull request:
   ```powershell
   .\gradlew testDebugUnitTest assembleDebug
   ```
5. Open a pull request describing what changed and how you verified it.
