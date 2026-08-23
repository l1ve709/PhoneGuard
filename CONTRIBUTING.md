# Contributing to PhoneGuard

Thanks for helping make phones safer! 🛡️

## Ways to contribute

- 🌍 **Translations** — add `app/src/main/res/values-xx/strings.xml` (~60 strings). Copy `values/strings.xml` as your starting point. Test on an emulator set to your language.
- 🐛 **Bug reports** — open an issue with: device model, Android version, steps to reproduce, expected vs actual behavior. Use [bug template]().
- 💡 **Feature requests** — open an issue tagged `enhancement`. Keep the "no server / SMS-first" philosophy in mind.
- 🔧 **Pull requests**
  1. Fork → create a branch (`feat/my-feature`)
  2. Java code follows the existing style; no new heavy dependencies without discussion
  3. Verify `./gradlew assembleRelease` passes locally
  4. Describe *what* and *why* in the PR body

## Ground rules

- No features that facilitate non-consensual surveillance (see SECURITY.md)
- Keep the app dependency-light and offline-capable
- All UI strings must go through string resources (no hardcoding)

## Development setup

See ["Building from Source"](README.md#️-building-from-source) in the README.
