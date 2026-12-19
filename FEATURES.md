# Features list

Every feature agreed in the planning chat, plus the supporting pieces needed to ship. **Phase** refers to [PLAN.md](PLAN.md). **Core** = agreed in the chat, **Support** = needed to make it work, **Later** = after v1.0.

## 1. AniList account

| # | Feature | Phase | Type |
|---|---------|-------|------|
| 1.1 | Log in with AniList | 2 | Core |
| 1.2 | Pull your Watching list automatically | 2 | Core |
| 1.3 | Pull your Planning list | 2 | Core |
| 1.4 | Use your AniList progress (episodes watched) | 2 | Core |
| 1.5 | Secure token storage, log out, re-login after 1 year | 2 | Support |
| 1.6 | Import your list from MyAnimeList or Kitsu by username, or any tracker's MyAnimeList XML export | 6 | Support |

## 2. Episode tracking

| # | Feature | Phase | Type |
|---|---------|-------|------|
| 2.1 | Next episode number and air date for each show | 1 | Core |
| 2.2 | Live countdown to the next episode | 1 | Core |
| 2.3 | "My shows" list sorted by soonest episode | 2 | Support |
| 2.4 | Works offline from a local cache | 2 | Support |

## 3. Notifications (the main feature)

| # | Feature | Phase | Type |
|---|---------|-------|------|
| 3.1 | Hourly background check, no server needed | 3 | Core |
| 3.2 | Notify on every new episode | 3 | Core |
| 3.3 | Pick a notification mode for each show | 4 | Core |
| 3.4 | **Every N episodes** (binge mode, the new idea) | 4 | Core |
| 3.5 | Season finished | 4 | Core |
| 3.6 | Off | 4 | Core |
| 3.7 | Progress-aware: "You're N episodes behind" | 4 | Core (optional) |
| 3.8 | Default mode for new shows | 4 | Support |
| 3.9 | Tap notification to open the show | 3 | Support |
| 3.10 | Quiet hours | 6 | Support |

## 4. Seasonal chart (AniChart-style)

| # | Feature | Phase | Type |
|---|---------|-------|------|
| 4.1 | Grid of this season's anime with countdowns | 5 | Core |
| 4.2 | Switch season and year | 5 | Core |
| 4.3 | Filter by format and genre; hide adult content | 5 | Support |
| 4.4 | Add a show to Watching/Planning from the chart | 5 | Core |
| 4.5 | Set a show's notification mode from the chart | 5 | Core |
| 4.6 | Show details page | 5 | Support |

## 5. App basics

| # | Feature | Phase | Type |
|---|---------|-------|------|
| 5.1 | Settings screen | 6 | Support |
| 5.2 | Light/dark/system theme, Material You | 6 | Support |
| 5.3 | First-run onboarding | 6 | Support |
| 5.4 | Rate-limit friendly (batched queries, caching, back-off) | 1–6 | Support |
| 5.5 | Accessibility | 6 | Support |
| 5.6 | Arabic + right-to-left | 6 | Later |
| 5.7 | Free, no ads, no payments | all | Core |

## 6. Publishing

| # | Feature | Phase | Type |
|---|---------|-------|------|
| 6.1 | Own name + "for AniList" | 7 | Core |
| 6.2 | "Unofficial" disclaimer and privacy policy | 7 | Core |
| 6.3 | Google Play release | 7 | Core |

## 7. Later ideas

| # | Feature | Phase | Type |
|---|---------|-------|------|
| 7.1 | Server push (FCM) instead of each phone checking | 8 | Later |
| 7.2 | iOS app | 8 | Later |
| 7.3 | "Airing today" widget | 8 | Later |
| 7.4 | Mark episode watched from the notification | 8 | Later |
| 7.5 | Manga chapter alerts | 8 | Later |
| 7.6 | Telegram / Discord alerts | 8 | Later |
