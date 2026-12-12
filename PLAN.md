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

**Work**
- Create the repo structure, licence (MIT suggested), README, contributing guide.
- Scaffold the Expo + TypeScript app with ESLint, Prettier, and strict TS.
- Set up GraphQL client + codegen against `https://graphql.anilist.co`.
- Register an API client at AniList developer settings (needed for OAuth in Phase 2).
- Set up CI (GitHub Actions): lint, type-check, unit tests on every PR.
- Pick a navigation library (Expo Router) and state approach (GraphQL cache + small Zustand store).
- Rough design: colour palette, typography, 5–6 key screen wireframes (Home, Search, Media detail, List, Profile).

**Accomplishments / milestone**
- ✅ App runs on an Android device/emulator and shows a "hello AniList" screen with live data from one query.
- ✅ CI passes on `main`.
- ✅ Wireframes for core screens committed to `/docs/design`.

---

## Phase 1 — Read-only browsing (MVP)

**Goal:** a useful app with no login required.

**Work**
- **Home / Discover:** trending now, popular this season, upcoming next season, all-time popular (anime and manga tabs).
- **Search:** text search with filters (format, genre, year, season, status, score), infinite scroll.
- **Media detail page:** cover/banner, synopsis, score, genres, tags, episodes/chapters, studios, airing status, relations, recommendations, characters and staff.
- **Character and staff pages** (basic).
- Spoiler tag handling and adult-content filter (off by default).
- Error, empty and loading states; retry and `429` back-off.

**Accomplishments / milestone**
- ✅ A user can find any anime or manga and read its full details.
- ✅ Internal test build (APK / Expo dev build) shared with 2–3 friends.
- ✅ Basic unit tests for query hooks and formatting helpers.

---

## Phase 2 — Accounts & list tracking

**Goal:** the core reason people use an AniList client: tracking.

**Work**
- **Login with AniList** via OAuth (implicit grant / PIN flow for mobile), token stored in secure storage, logout.
- **My lists:** Watching/Reading, Planning, Completed, Paused, Dropped, Repeating, plus custom lists.
- **Quick progress update:** +1 episode/chapter from the list in one tap.
- **Full list editor:** status, score (respecting the user's score format), progress, start/finish dates, rewatches, notes, private flag.
- Add/remove from list on the media detail page.
- Sort and filter lists; list/grid view toggle.
- Optimistic updates with rollback on failure.

**Accomplishments / milestone**
- ✅ A logged-in user can manage their whole AniList library from the app, and changes appear on anilist.co.
- ✅ Token handled securely; no secrets in the repo.
- ✅ Tests for mutations and score-format conversions.

---

## Phase 3 — Social & profile

**Goal:** the community side of AniList.

**Work**
- **Profile page:** avatar, banner, bio (markdown rendering), stats overview, favourites.
- **Stats:** watch time, genres, scores distribution, formats (charts).
- **Activity feed:** following / global feeds, text and list activities, likes, replies, posting a text status.
- **Follow / unfollow** users; view other users' profiles and lists.
- **Favourites:** toggle favourite on media, characters, staff, studios.
- **Reviews** (read) and recommendations voting (stretch).

**Accomplishments / milestone**
- ✅ Profile and stats screen matches the depth of the website's profile.
- ✅ A user can read and post to their activity feed.

---

## Phase 4 — Airing & notifications

**Goal:** never miss an episode.

**Work**
- **Airing calendar:** weekly schedule, filtered to "on my list" or everything, in the user's local time zone.
- **Countdown** to the next episode on detail and list screens.
- **AniList notifications** inbox (airing, follows, likes, replies), with unread badge.
- **Local push reminders** for new episodes of shows the user is watching (background fetch, no server needed).
- Settings to control which reminders fire.

**Accomplishments / milestone**
- ✅ Users get a reminder on their phone when an episode of a show they watch airs.
- ✅ Notifications inbox mirrors AniList's.

---

## Phase 5 — Polish, performance & offline

**Goal:** make it feel like a finished product.

**Work**
- Persisted GraphQL cache; lists and recently viewed media work offline; queued list edits sync when back online.
- Image caching and list virtualisation for big libraries (1,000+ entries).
- Theming: light/dark/AMOLED, accent colour (optionally from AniList profile colour).
- Accessibility pass: screen reader labels, contrast, dynamic font size.
- Localisation scaffolding (English first; Arabic with RTL as a stretch).
- Crash and error reporting (Sentry or similar, opt-in).
- Home screen widget for "airing today" (stretch).

**Accomplishments / milestone**
- ✅ App opens to the user's list in under 2 seconds on a mid-range Android phone.
- ✅ Edits made offline sync correctly.
- ✅ Accessibility checklist passed.

---

## Phase 6 — Beta & release

**Goal:** get it into people's hands.

**Work**
- Closed beta (Google Play internal testing / TestFlight), feedback form.
- Fix top bugs from beta; end-to-end tests for login, list edit, search (Maestro or Detox).
- Store assets: icon, screenshots, description with clear "unofficial, not affiliated with AniList" disclaimer, privacy policy page.
- Release builds via EAS Build; versioning and changelog.
- Publish on Google Play (and/or GitHub Releases / F-Droid); App Store after.

**Accomplishments / milestone**
- ✅ v1.0 public on at least one store.
- ✅ Privacy policy and disclaimer live.
- ✅ Release process documented so updates are one command.

---

## Phase 7 — Post-launch (ongoing)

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

Each phase becomes a GitHub milestone, and each bullet under "Work" becomes an issue. Tick the ✅ items in this file as they land.
