# Episode alerts for AniList (working title)

A free Android app that tells you when new anime episodes drop, **your way**: every episode, every N episodes so you can binge, only when the season ends, or off. Log in with AniList and your Watching list is already there. Includes an AniChart-style seasonal chart.

> Unofficial. Not affiliated with or endorsed by AniList. Data from the [AniList API](https://docs.anilist.co).

## Status

Planning. See **[PLAN.md](PLAN.md)** for the phased roadmap with steps, and **[FEATURES.md](FEATURES.md)** for every planned feature.

## Roadmap

- [ ] **Phase 0** — Setup (Kotlin + Compose project, CI)
- [ ] **Phase 1** — First AniList query: next episode for 3 shows
- [ ] **Phase 2** — Log in with AniList + Watching list with countdowns
- [ ] **Phase 3** — Notifications for every episode
- [ ] **Phase 4** — Notification modes: every N, season end, off
- [ ] **Phase 5** — Seasonal chart
- [ ] **Phase 6** — Polish
- [ ] **Phase 7** — Publish on Google Play
- [ ] **Phase 8** — Later: iOS, server push, extras

## Stack

Kotlin, Jetpack Compose, Apollo Kotlin (GraphQL), Room, WorkManager, Hilt.
