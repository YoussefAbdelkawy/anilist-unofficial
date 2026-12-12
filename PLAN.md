# AniList Unofficial — Project Plan

A full, phased plan for building an unofficial AniList client: browse and search anime and manga, track your lists, and stay on top of what is airing, all powered by the public [AniList GraphQL API](https://docs.anilist.co).

> **Assumptions.** This plan was written without access to the original planning chat, so it assumes:
> - A **cross-platform mobile app** (Android first, iOS second), with a web build as a bonus.
> - **Stack:** Expo (React Native) + TypeScript, Apollo Client or urql for GraphQL, GraphQL Code Generator for typed queries.
> - A **solo or very small team**, working part time.
> - Non-commercial, open source, clearly labelled as not affiliated with AniList.
>
> If any of these are wrong (for example a web app, Flutter, or a desktop app), the phases and milestones still hold; only the tooling lines change.

---

## Guiding principles

1. **Ship a usable app early.** Every phase ends with something you can install and use.
2. **Respect the API.** AniList rate-limits requests (90 per minute normally, lower when degraded; see [rate limiting](https://docs.anilist.co/guide/rate-limiting)). Cache aggressively, batch queries, back off on `429`.
3. **Offline-friendly.** Lists and recently viewed entries should open without a network.
4. **Accessible and fast.** Dark mode, large text support, screen reader labels, and smooth lists from day one.

---

## Phase overview

| # | Phase | Goal | Rough length |
|---|-------|------|--------------|
| 0 | Foundations | Repo, tooling, API access, design direction | 1 week |
| 1 | Read-only browsing (MVP) | Discover and view anime/manga without logging in | 2–3 weeks |
| 2 | Accounts & list tracking | Log in with AniList and manage your lists | 2–3 weeks |
| 3 | Social & profile | Profiles, activity feed, favourites, stats | 2–3 weeks |
| 4 | Airing & notifications | Airing calendar, episode reminders, AniList notifications | 2 weeks |
| 5 | Polish, performance & offline | Caching, offline mode, accessibility, theming | 2 weeks |
| 6 | Beta & release | Testing, store listings, launch | 2 weeks |
| 7 | Post-launch | Feedback loop and extra features | ongoing |

---

## Phase 0 — Foundations

**Goal:** everything needed so feature work can start without friction.

**Steps**
1. Add licence (MIT), `CONTRIBUTING.md`, issue and PR templates.
2. Scaffold the app: `npx create-expo-app` with TypeScript and Expo Router.
3. Add ESLint, Prettier and strict `tsconfig`; add a `pre-commit` hook.
4. Add the GraphQL client (urql or Apollo) pointing at `https://graphql.anilist.co`.
5. Set up GraphQL Code Generator; write one test query (trending anime) and generate types.
6. Show that query's results on a placeholder home screen.
7. Add Jest + React Native Testing Library with one passing test.
8. Add GitHub Actions: lint, type-check, test on every PR.
9. Create a free app entry at anilist.co/settings/developer (self-serve, takes two minutes, no approval or API key) and put its client id in app config. This is only what makes the "Log in with AniList" button work; public data needs nothing at all.
10. Draw wireframes for Home, Search, Media detail, List, Profile; pick colours and fonts; commit to `docs/design`.
11. Create GitHub milestones for Phases 1–6 and open issues from [FEATURES.md](FEATURES.md).

**Accomplishments / milestone**
- ✅ App runs on an Android device/emulator and shows a "hello AniList" screen with live data from one query.
- ✅ CI passes on `main`.
- ✅ Wireframes for core screens committed to `/docs/design`.

---

## Phase 1 — Read-only browsing (MVP)

**Goal:** a useful app with no login required.

**Steps**
1. Build the app shell: bottom tabs (Home, Search, Lists, Profile) with placeholder screens.
2. Build shared UI: media card, horizontal carousel, grid, loading skeleton, error and empty states.
3. Add a network wrapper that handles errors, retries and `429` back-off.
4. Home: write queries for trending, popular this season, upcoming, all-time popular; add anime/manga tabs.
5. Search: text input with debounce, results list with infinite scroll.
6. Search: filters sheet (format, genre, tags, year, season, status, score, country) and sort options.
7. Media detail: header (cover, banner, titles), synopsis with spoiler handling, score and rankings.
8. Media detail: info section (episodes/chapters, studios, status), genres and tags.
9. Media detail: relations, recommendations, characters and staff carousels.
10. Character and staff pages; studio page if time allows.
11. Adult content filter (off by default).
12. Write tests for query hooks and formatters; fix bugs.
13. Make an internal Android build and share with 2–3 testers.

**Accomplishments / milestone**
- ✅ A user can find any anime or manga and read its full details.
- ✅ Internal test build (APK / Expo dev build) shared with 2–3 friends.
- ✅ Basic unit tests for query hooks and formatting helpers.

---

## Phase 2 — Accounts & list tracking

**Goal:** the core reason people use an AniList client: tracking.

**Steps**
1. Implement the AniList OAuth flow (implicit grant) with `expo-auth-session`.
2. Store the token in `expo-secure-store`; attach it to GraphQL requests; add log out.
3. Fetch the viewer: name, avatar, title language, score format, adult setting; apply them app-wide.
4. Lists screen: tabs per status plus custom lists, using `MediaListCollection`.
5. Add sort, filter and list/grid toggle.
6. One-tap +1 progress with optimistic update and rollback.
7. Full entry editor sheet: status, score (in the user's format), progress, dates, rewatches, notes, private.
8. Add / edit / remove buttons on the media detail page.
9. Auto-mark Completed when the last episode/chapter is reached (optional prompt).
10. Tests for mutations and score-format conversion.
11. Check edits show up correctly on anilist.co; internal build to testers.

**Accomplishments / milestone**
- ✅ A logged-in user can manage their whole AniList library from the app, and changes appear on anilist.co.
- ✅ Token handled securely; no secrets in the repo.
- ✅ Tests for mutations and score-format conversions.

---

## Phase 3 — Social & profile

**Goal:** the community side of AniList.

**Steps**
1. Profile header: avatar, banner, bio with markdown rendering.
2. Favourites section and favourite toggle on media, character, staff, studio pages.
3. Stats screen: watch time, genres, scores, formats with charts.
4. View other users: profile page, their lists, follow / unfollow.
5. Activity feed: following and global tabs, text and list activities.
6. Likes and replies on activities.
7. Post a text status.
8. Score distribution chart and reviews on media pages.
9. Recommendation voting (stretch).
10. Tests and an internal build.

**Accomplishments / milestone**
- ✅ Profile and stats screen matches the depth of the website's profile.
- ✅ A user can read and post to their activity feed.

---

## Phase 4 — Airing & notifications

**Goal:** never miss an episode.

**Steps**
1. Airing schedule query for the current week; convert times to local time zone.
2. Calendar screen with day tabs; filter "on my list" vs everything.
3. Next-episode countdown on media detail and list entries.
4. Notifications inbox from AniList, with unread badge on the tab.
5. Mark notifications as read.
6. Set up `expo-notifications` and permission prompt.
7. Background task that checks the schedule and schedules local reminders for shows the user is watching.
8. Reminder settings: global on/off and per-show.
9. Test reminders on a real device across time zones.

**Accomplishments / milestone**
- ✅ Users get a reminder on their phone when an episode of a show they watch airs.
- ✅ Notifications inbox mirrors AniList's.

---

## Phase 5 — Polish, performance & offline

**Goal:** make it feel like a finished product.

**Steps**
1. Persist the GraphQL cache to storage; open lists and recent pages offline.
2. Queue list edits made offline and sync when back online.
3. Switch to fast image caching (`expo-image`) and virtualised lists (FlashList).
4. Profile a 1,000+ entry list on a mid-range phone and fix slow spots.
5. Themes: light, dark, AMOLED; accent colour.
6. Accessibility pass: labels, contrast, dynamic text size.
7. Localisation setup; Arabic with RTL as stretch.
8. Opt-in crash reporting.
9. "Airing today" widget (stretch).

**Accomplishments / milestone**
- ✅ App opens to the user's list in under 2 seconds on a mid-range Android phone.
- ✅ Edits made offline sync correctly.
- ✅ Accessibility checklist passed.

---

## Phase 6 — Beta & release

**Goal:** get it into people's hands.

**Steps**
1. Set up EAS Build and versioning; write a changelog.
2. Closed beta on Google Play internal testing (TestFlight for iOS if ready); add a feedback form.
3. Add end-to-end tests (Maestro) for login, list edit and search.
4. Fix the top bugs from beta.
5. Make store assets: icon, screenshots, description with the "unofficial" disclaimer.
6. Publish a privacy policy page.
7. Release v1.0 on Google Play and GitHub Releases; App Store after.
8. Document the release process in `docs/release.md`.

**Accomplishments / milestone**
- ✅ v1.0 public on at least one store.
- ✅ Privacy policy and disclaimer live.
- ✅ Release process documented so updates are one command.

---

## Phase 7 — Post-launch (ongoing)

**Steps** (repeat each cycle)
1. Collect feedback from store reviews and GitHub issues.
2. Pick the next features from the list below and [FEATURES.md](FEATURES.md).
3. Build, test, release, and update the changelog.

Ideas to pick from based on feedback:
- Forum/threads reading and replying.
- Manga/anime import & export, list backups.
- Tablet and foldable layouts; full web build; desktop via Tauri/Electron.
- Advanced search presets and saved filters.
- Multiple accounts.
- iOS widgets, Wear OS / watch complications.

**Accomplishments / milestone**
- ✅ Regular release cadence (e.g. monthly) with public changelog.
- ✅ Issue templates and roadmap labels so contributors can pick up work.

---

## Cross-cutting concerns

- **API etiquette:** follow AniList's [terms and API guidance](https://docs.anilist.co); identify the client; don't scrape; respect rate limits.
- **Security:** OAuth token in secure storage only; never log tokens; client id in config, not hard-coded secrets.
- **Testing:** unit (Jest), component (React Native Testing Library), E2E (Maestro) by Phase 6.
- **Branding:** do not use AniList's logo as the app icon; name and visuals must make clear it's unofficial.

## Suggested repo layout

```
app/            # Expo Router screens
src/api/        # GraphQL documents + generated types
src/components/ # shared UI
src/features/   # lists, search, profile, airing, ...
src/lib/        # helpers (score formats, dates, storage)
docs/           # design, decisions (ADRs), release notes
```

## Tracking progress

Each phase becomes a GitHub milestone, and each step becomes an issue. The full features list is in [FEATURES.md](FEATURES.md). Tick the ✅ items in this file as they land.
