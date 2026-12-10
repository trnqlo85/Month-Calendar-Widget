# Planned for Next Update (v1.4)

- **Multi-language support (Localization):**
  - Move hardcoded UI strings from layouts and Kotlin files into `res/values/strings.xml` and add translated string resources (for example, Portuguese, Spanish, etc.) so Setup, Settings, and widget text follow the user's phone language.
  - Make weekday initials (`M T W T F S S`) and the agenda date header (currently using English ordinals like `10th December`) locale-aware so they never mix languages on non-English devices.
- **Time format option (AM/PM vs. 24h):**
  - Add an explicit time format selector in Settings (**System / 12h AM-PM / 24h**) so users can override the phone's default clock format for event times and last-synced timestamps.
