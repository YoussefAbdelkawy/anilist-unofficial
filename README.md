# Episode alerts for AniList (working title)

A free Android app that tells you when new anime episodes drop, **your way**: every episode, every N episodes so you can binge, only when the season ends, or off. Log in with AniList and your Watching list is already there. Includes an AniChart-style seasonal chart.

> Unofficial. Not affiliated with or endorsed by AniList. Data from the [AniList API](https://docs.anilist.co).

## Status

Planning. See **[PLAN.md](PLAN.md)** for the phased roadmap with steps, and **[FEATURES.md](FEATURES.md)** for every planned feature.

## Roadmap

- [x] **Phase 0** — Setup (Kotlin + Compose project, CI) — only the AniList client ID is left for you
- [ ] **Phase 1** — First AniList query: next episode for 3 shows
- [ ] **Phase 2** — Log in with AniList + Watching list with countdowns
- [ ] **Phase 3** — Notifications for every episode
- [ ] **Phase 4** — Notification modes: every N, season end, off
- [ ] **Phase 5** — Seasonal chart
- [ ] **Phase 6** — Polish
- [ ] **Phase 7** — Publish on Google Play
- [ ] **Phase 8** — Later: iOS, server push, extras

## Getting started

1. Install [Android Studio](https://developer.android.com/studio) and open this folder.
2. Download the AniList schema once (Apollo uses it to generate Kotlin code for each query), then commit it:
   ```
   ./gradlew :app:downloadAnilistApolloSchemaFromIntrospection
   ```
   This writes `app/src/main/graphql/schema.graphqls`.
3. For login (needed from Phase 2): create an app at [anilist.co/settings/developer](https://anilist.co/settings/developer) with the redirect URL `anilistunofficial://auth`, then add its client ID to `local.properties` (never committed):
   ```
   anilist.clientId=12345
   ```
4. Run the `app` configuration on a phone or emulator.

Useful commands: `./gradlew spotlessApply` (fix formatting), `./gradlew :app:testDebugUnitTest` (tests), `./gradlew :app:lintDebug` (lint).

## Test builds

Installable APKs are on the [Releases](../../releases) page. To make a new one, open Releases > Draft a new release, type a new tag such as `v0.1.0`, and publish it (or push the tag yourself). The "Test release" workflow then builds the APK and attaches it to that release within a few minutes.

The workflow needs these repository secrets (Settings > Secrets and variables > Actions):

- `ANILIST_CLIENT_ID`: the same client ID as in `local.properties`. Required, or login won't work.
- `MAL_CLIENT_ID`: optional. A client ID from [myanimelist.net/apiconfig](https://myanimelist.net/apiconfig) (app type "Android", any redirect URL). With it, the import screen can read a MyAnimeList list by username; without it, people import MyAnimeList's export file instead. Locally, put it in `local.properties` as `mal.clientId=...`.
- `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`: optional. Without them each APK is signed with a different throwaway key, so you must uninstall the old version before installing a new one (which also clears your settings).

## Project layout

```
app/src/main/java/.../
  data/     AniList API, local database, settings
  domain/   notification rules and other app logic
  ui/       screens and theme
app/src/main/graphql/   AniList schema and GraphQL queries
```

## Stack

Kotlin, Jetpack Compose, Apollo Kotlin (GraphQL), Room, DataStore, WorkManager, Hilt, Coil. Gradle 9.7, Android Gradle Plugin 9.3, min SDK 26, target SDK 36.
