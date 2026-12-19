# Project Plan

An Android app, built on AniList, that tells you when new anime episodes drop, **the way you want**: every episode, every N episodes (binge mode), only when the season ends, or not at all. It also has an AniChart-style seasonal chart.

This plan follows what was agreed in the original planning chat. The full features list is in [FEATURES.md](FEATURES.md).

## What we agreed

- **Data source: the AniList API** (`https://graphql.anilist.co`). AniChart is made by the AniList team and uses the same API, so it's the same data. The API is free for non-commercial use, and reading public data (like airing schedules) needs no key or account.
- **Log in with AniList.** The app pulls your Watching and Planning lists, so you don't re-add shows. This also keeps the app within AniList's terms, which only allow tracker-style apps that sync with AniList accounts.
- **The new part:** a notification mode for each show, including **"every N episodes"**, which no existing app offers.
- **Free, no ads, no payments** = non-commercial, so no permission from AniList is needed.
- **Android first**, in **Kotlin + Jetpack Compose**. iOS maybe later.
- **No server at first.** WorkManager on the phone checks the schedule every hour and shows local notifications.
- **Publish on Google Play** ($25 one-time fee).

## Rules to respect (AniList terms)

- **Name:** don't call it just "AniList" or "AniChart". Safest is your own name plus "for AniList" (e.g. "BingeBell for AniList", "Drop Alert for AniList"). Google Play can reject an app whose main name is another company's brand. *Decision needed before Phase 7.*
- **No mass downloading:** only request what's needed (the user's list and the current season's schedule). Never copy the whole database.
- **Rate limits:** stay well under AniList's limit (90 requests/minute normally). Batch shows into one query and cache results.
- **If ads are ever added,** re-check the official terms first.

## Phase overview

| # | Phase | You end up with |
|---|-------|-----------------|
| 0 | Setup | A project that builds, with CI |
| 1 | First AniList query | The next episode of 3 shows shown on screen |
| 2 | Login + Watching list | Your own Watching list with countdowns |
| 3 | Every-episode notifications | A working app you use yourself |
| 4 | Notification modes | Every N episodes, season end, off, progress-aware alerts |
| 5 | Seasonal chart | An AniChart-style screen for the whole season |
| 6 | Polish | Settings, offline cache, themes, reliability |
| 7 | Publish on Google Play | v1.0 live on Play |
| 8 | Later | iOS, server push, extras |

Phases 1–3 already give you an app you can use every day.

---

## Phase 0 — Setup

**Steps**
1. Install Android Studio and create an "Empty Compose Activity" project (Kotlin, min SDK 26).
2. Pick the app's working name and package id (e.g. `com.yourname.bingebell`). The final name can wait until Phase 7.
3. Add dependencies: Apollo Kotlin (GraphQL), Hilt (DI), Room (local storage), DataStore (settings), WorkManager, Coil (images), Navigation Compose.
4. Download AniList's GraphQL schema into the project so Apollo generates typed Kotlin classes.
5. Set up the folders: `data/` (API, database), `domain/` (notification logic), `ui/` (screens).
6. Add ktlint/detekt and one unit test.
7. Add GitHub Actions: build, lint and unit tests on every push.
8. Create an app entry at anilist.co/settings/developer (free, self-serve, about two minutes): name + redirect URI `anilistunofficial://auth`. Save the client ID in `local.properties`, not in git. This is only for the login button in Phase 2.

**Done when**
- ✅ The app builds and runs on a phone or emulator.
- ✅ CI is green.

---

## Phase 1 — First AniList query

**Steps**
1. Write a GraphQL query that gets a show's `nextAiringEpisode { episode airingAt timeUntilAiring }`, title, cover and total episodes.
2. Make a repository function `getNextEpisode(mediaId)` that calls it with Apollo.
3. Hard-code 3 show IDs you're watching.
4. Show them in a simple Compose list: cover, title, "Episode 7 in 2d 4h".
5. Add a live countdown that updates every minute.
6. Handle loading, errors and "no next episode" (finished or not yet scheduled).
7. Unit test the countdown formatting.

**Done when**
- ✅ The screen shows the next episode number and date for 3 real shows.

---

## Phase 2 — Login with AniList + your Watching list

**Steps**
1. Add a "Log in with AniList" button that opens AniList's login page (implicit grant) in a Custom Tab.
2. Catch the redirect (`anilistunofficial://auth#access_token=...`) and save the token in EncryptedSharedPreferences.
3. Send the token with every API request; add log out.
4. Get the logged-in user (`Viewer`): name, avatar, title language preference.
5. Fetch the user's **Watching** and **Planning** lists (`MediaListCollection`), including progress.
6. Replace the hard-coded shows with the Watching list, with countdowns, sorted by soonest episode.
7. Save the list in Room so it opens instantly and works offline.
8. Pull-to-refresh.
9. Handle token expiry (tokens last 1 year, with no refresh): send the user back to log in.

**Done when**
- ✅ You log in and see your own Watching list with countdowns.

---

## Phase 3 — Notifications for every episode

**Steps**
1. Add a notification channel ("New episodes") and ask for notification permission (Android 13+).
2. Write a `CheckAiringWorker` (WorkManager, every hour, only with network).
3. The worker gets the airing schedule for all followed shows in **one** batched query.
4. Compare with what's stored in Room: if an episode has aired since the last check, show a notification ("Frieren — Episode 8 is out").
5. Store "last notified episode" per show so nothing is sent twice.
6. Tapping the notification opens the show in the app (or on AniList).
7. Test on a real phone with battery saver and after a reboot.

**Done when**
- ✅ Your phone notifies you when a new episode of a show you're watching airs. **You can now use the app yourself.**

---

## Phase 4 — Notification modes (the new part)

**Steps**
1. Add a `notifyMode` per show in Room: `EVERY_EPISODE`, `EVERY_N`, `SEASON_END`, `OFF`, plus `n` for every-N.
2. Add a mode picker on each show (bottom sheet): the 4 modes, with a number picker for N.
3. **Every N:** keep a counter of aired episodes since the last alert, and notify when it reaches N ("3 new episodes of Dandadan are ready to binge").
4. **Season end:** notify when the final episode airs (`episodes` count reached, or status becomes FINISHED).
5. **Off:** no alerts, but the show stays on the list.
6. Default mode setting for new shows.
7. **Progress-aware alerts (optional):** use the user's AniList progress to notify "You're 3 episodes behind".
8. Unit tests for every mode, including edge cases: delays, double episodes, unknown episode count.

**Done when**
- ✅ Each show can have its own mode, and every-N and season-end alerts fire correctly.

---

## Phase 5 — Seasonal chart

**Steps**
1. Query the current season's anime (`Page { media(season, seasonYear, type: ANIME) }`), paged, sorted by popularity.
2. Grid screen like AniChart: cover, title, studio, genres, countdown to next episode.
3. Switch between seasons (winter, spring, summer, fall) and years.
4. Filters: format (TV, movie, ONA), genre; hide adult content.
5. A button on each card: "Add to Watching/Planning" (saves to AniList) and set its notification mode.
6. Show page: synopsis, episode count, airing schedule, link to AniList.
7. Cache each season so it isn't re-downloaded every time.

**Done when**
- ✅ You can browse the season, add a show, and pick its alert mode from one screen.

---

## Phase 6 — Polish

**Steps**
1. Settings screen: default mode, quiet hours, check frequency, log out.
2. Themes: light, dark, follow system; Material You colours.
3. Bottom navigation: My shows, Seasonal chart, Settings.
4. Back-off and retry on errors and rate limits (HTTP 429).
5. Empty states and first-run onboarding (log in → pick modes).
6. Accessibility: content descriptions, large text, contrast.
7. Optional: Arabic translation with right-to-left layout.
8. Opt-in crash reporting (Firebase Crashlytics).
9. Import a list from MyAnimeList or Kitsu (by username) or another tracker (MyAnimeList XML export) into AniList, so people can switch easily.

**Done when**
- ✅ A friend can install it and set it up without help.

---

## Phase 7 — Publish on Google Play

**Steps**
1. **Choose the final name** ("___ for AniList") and make an icon that doesn't use AniList's logo.
2. Write a short privacy policy (what's stored: the AniList token and your list, on the phone only) and host it on GitHub Pages.
3. Create a Google Play developer account ($25 one-time).
4. Make a signed release build (AAB); set up versioning.
5. Store listing: description with "Unofficial, not affiliated with AniList", screenshots, data safety form.
6. Closed testing with friends (Play requires testers before production for new personal accounts), then fix bugs.
7. Release to production.

**Done when**
- ✅ v1.0 is live on Google Play.

---

## Phase 8 — Later

- **Server push:** if many people use it, move the hourly check to a small free server or GitHub Actions + Firebase Cloud Messaging, so phones don't each call AniList.
- **iOS** version (App Store costs $99/year).
- Home screen widget: "Airing today".
- Update AniList progress straight from a notification ("Mark ep 8 watched").
- Manga chapter alerts.
- Telegram/Discord alerts as an option.

## Costs

| Item | Cost |
|------|------|
| AniList API | Free (non-commercial) |
| Google Play | $25 once |
| Notifications (local / FCM) | Free |
| Server | None needed at first |
| App Store (later) | $99/year |
