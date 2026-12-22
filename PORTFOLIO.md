# Portfolio: TSEBO

*A living document. Updated as the project progresses.*

**Author:** Fofo Collin Moleme ([@Collin440](https://github.com/Collin440))
**Status:** Pre-alpha: splash, contents page, accounts, onboarding and lens grid built; next: real content and the Brief
**Started:** October 2026
**Repo:** `https://github.com/Collin440/tsebo`

---

## 1. The project in one paragraph

TSEBO ("knowledge" in Setswana and Sesotho; tagline: *research. discover. engineer.*) is a mobile-first, anti-doomscroll app for African builders. It delivers a finite daily brief of research papers, tech news and build logs, with lenses that make each item useful to a student, an engineer or a researcher. Its success metric is "closed the app and built something", not time-on-app.

## 2. The problem

The problem is not a shortage of developer content. It is that content arrives through infinite feeds tuned for outrage and urgency, and that local (African) news, papers and events are scattered across many platforms and chat groups. Q&A sites cannot hold process knowledge, and general communities are noisy.

## 3. My goals

- Build a real, deployed product, not a tutorial clone
- Learn Kotlin Multiplatform and Compose Multiplatform properly
- Show end-to-end engineering with a single backend: Supabase with Row Level Security and Edge Functions
- Design for attention and accessibility, and treat both as engineering requirements
- Practise open-source collaboration (docs, ADRs, issues, reviews)
- Get serious early users and learn from their feedback

## 4. Skills this project demonstrates

| Area | What I'm using |
|---|---|
| Mobile / cross-platform | Kotlin Multiplatform, Compose Multiplatform (Android first) |
| Backend and data | Supabase: Postgres, Auth, Row Level Security, Realtime |
| Serverless | Supabase Edge Functions (Deno) with scheduled ingestion (planned) |
| AI | Source-first summarisation of papers and articles (not a chatbot) (planned) |
| Security | RLS on every table, service-role key kept out of the app |
| Dark design system; reduced-motion hooks in place; contrast check still to do |
| Engineering practice | Architecture decision records, documentation, code review, CI |

## 5. Architecture overview

*(Diagram to be added.)*

- **App:** shared Kotlin module (models, Ktor client, Supabase client, lens logic) with Compose UI on top
- **Backend:** Supabase for auth, data and realtime threads
- **Ingestion:** a scheduled Edge Function fetches RSS, arXiv and OpenAlex, upserts items, then a summarise function writes AI summaries
- **Admin:** a moderation queue and basic stats
- **Core tables:** profiles, hubs, items, summaries, threads, posts, reactions, events, flags, invites

Detailed decisions live in [`docs/decisions/`](docs/decisions).

## 6. Key decisions (ADR log)

| # | Decision | Why | Status |
|---|---|---|---|
| 001 | Kotlin Multiplatform, mobile first (Android, then iOS) | One codebase, Android users first, iOS after the beta | Accepted |
| 002 | Supabase as the only backend (no DynamoDB / AWS in v0.1) | Two databases means double the modelling and sync work | Accepted |
| 003 | Edge Functions + free cron instead of Lambda + EventBridge | One console, one bill (zero) | Accepted |
| 004 | Finite daily Brief instead of an infinite feed | The core differentiator and the anti-doomscroll thesis | Accepted |
| 005 | Role-aware lenses instead of separate feeds | One app, four audiences | Accepted |
| 006 | Events list + city filter; map deferred to v0.2 | Removes billing risk and about 2 weeks of work | Accepted |
| 007 | Web deferred; mobile first | Compose for web is still Beta and not needed for the beta | Accepted |
| 008 | Invite-only closed beta, recruited by role | Validate all personas, not just one | Accepted |
| 009 | Manual-style contents page as a finite, animated navigation screen | Fits the anti-doomscroll thesis: the page has a bottom, and live status counts replace page numbers | Accepted |
| 010 | One shared motion system: short ease-out fades and slides that animate only transparency, position and scale | Keeps motion consistent and cheap to render, and suits a calm dark interface | Accepted |
| 011 | (number not used) | | |
| 012 | Hub counts come from a database view (hub_summaries) with security_invoker | One request instead of many, and the view still respects Row Level Security | Accepted |
| 013 | Supabase URL and publishable key are injected at build time from local.properties | Keys stay out of the repo, and only the public key ever ships in the app | Accepted |
| 014 | Ktor CIO HTTP engine is declared in both androidMain and jvmMain | Ktor finds its engine on the classpath at runtime; with none, the Supabase client crashes at startup | Accepted |
| 015 | Supabase client creation is wrapped in runCatching in App.kt | A setup failure shows the error state with retry instead of crashing the app | Accepted |
| 016 | Desktop reads supabase.url and supabase.key from local.properties at startup | BuildConfig only exists on Android, so desktop loads the same file and the same key names itself | Accepted |
| 017 | Decorative patterns are drawn in code with Compose Canvas, with no image files | Works the same on Android and desktop, stays sharp at any size, adds nothing to the app size, and can be animated and generated by an algorithm | Accepted |
| 018 | Pattern motion is slow (30 second loop), is read only while drawing, and has an animate flag | Keeps the screen comfortable to read, avoids redrawing the whole screen on every frame, and leaves room for a reduce-motion setting later | Accepted |
| 019 | SonaGrid: a Lusona-inspired dot grid with Truchet-style arcs, generated from a seed and drawn in code | The pattern is unique to TSEBO, identical on Android and desktop, and a daily seed can later give each edition its own pattern. It is inspired by Chokwe Lusona drawings, not a copy of any traditional design, and the inspiration will be credited in the app | Accepted |
| 020 | Tiles flip orientation slowly and independently (18 to 33 second cycles), driven by one frame clock that only the drawing code reads | Only a few tiles move at any moment, so the screen stays calm to read next to; no recomposition per frame; animate = false is the hook for a reduce-motion setting | Accepted |
| 021 | Pattern seed is the UTC day count since 1970 (editionDay), multiplied by 31 plus a per-grid salt | Each day gets its own pattern with no server, storage or images, and the two grids on a screen still differ from each other. UTC rolls over at 02:00 in South Africa; once the Brief has a real edition date from Supabase, the seed will come from that date so the pattern and the edition always agree | Accepted |
| 022 | One profile per account, created by a database trigger at sign-up, with a random sigil_seed generated by the database | A profile always exists after sign-up, the app never has to create one, and the Sigil reveals nothing about the account because it is not derived from the email or the user id | Accepted |
| 023 | Clients can read their own profile and update only handle, display_name, role, lens and interests; there is no insert policy | Row Level Security alone would let a user set their own role_verified or change their sigil_seed, so column permissions close that gap; the sign-up trigger creates the row, so clients never insert | Accepted |
| 024 | Roles map to lenses: developer to builder, researcher to research, student and engineer keep their names; the lens for professor is not decided yet | The profile stores both, so the onboarding screen can offer a default lens from the role while the person can still choose; the professor case stays open until the lenses are built | Accepted |
| 025 | Supabase Auth is wrapped in AuthRepository, which exposes our own AuthState (Loading, SignedIn, SignedOut) and AuthResult (Success or Failure with a friendly message) | Screens never see the library's types, so a library change touches one file; errors are turned into messages that are safe to show; passwords are passed straight to the library and never logged or stored | Accepted |
| 026 | One Supabase client is created once in App.kt and shared by the hubs repository and the auth repository; a temporary session status line on the contents page shows the state | Hubs and auth use the same publishable key and session, a setup failure still lands in the error state, and the status line lets the session be checked on a real phone until the sign-in screens replace it | Accepted |
| 027 | Navigation follows the session: when the splash finishes, signed-out people go to sign-in and signed-in people go to the contents page, and the app re-routes whenever the session changes; if the session does not resolve within 5 seconds the app falls back to sign-in | Sign-in and sign-out need no manual navigation, and a stuck session check can never trap someone on the splash; the offline case with a saved session still needs testing | Accepted |
| 028 | Auth screens use real text fields (BasicTextField inside TerminalField) with a terminal look, and Canvas is decoration only | Keyboard types, IME actions, selection, paste and screen readers keep working; only the look is custom | Accepted |
| 029 | Confirm email is OFF in Supabase for development, and the sign-up screen already shows a "check your email" message | Sign-up signs people in straight away while building; BEFORE THE BETA confirmation must be turned back on, with custom SMTP set up and the sign-up message tested | Accepted |
| 030 | The sign-up screen enforces a minimum password length of 8 itself, with a confirm field | No minimum-length setting was found in the Supabase dashboard; the check is a courtesy to the person, not security, and the setting should be looked for again before the beta | Accepted |
| 031 | The Sigil is a 6 by 6 mirrored dot-and-arc avatar drawn in Canvas from the profile's sigil_seed, building itself tile by tile in 1 second, with an animate flag for a static version | The app has no images, so a seeded pattern is each person's avatar; the left half comes from the seed and the right half mirrors it so it reads as a badge; the same seed always gives the same Sigil on every device | Accepted |
| 032 | ProfileRepository reads only the signed-in person's own id and sigil_seed, and a failed read simply shows no Sigil instead of an error | Row Level Security already returns only the person's own row, the id filter is a second layer, and a missing avatar must never block signing in or reading the Brief | Accepted |
| 033 | TileLock is a strip of dot-and-arc tiles that lock in as characters are typed, reaching full at 12 characters, drawn in Canvas as decoration only; it rewards length and is NOT a password strength meter | It gives the sign-in screen a signature moment tied to typing without ever suggesting a password is good or bad; the real text field, keyboard and accessibility are untouched; animation state is read while drawing; animate = false gives a static version for reduced motion | Accepted |
| 034 | Any failed sign-in attempt, including a network error, shakes and reassembles the tiles in 0.8 seconds | The screen cannot yet tell a wrong password from a connection problem, so every failure gets the same short feedback; this can be refined when errors are told apart | Accepted |
| 035 | Onboarding is a screen of real selectable rows (radio buttons for role and lens, checkboxes for interests taken from the hubs table), and a signed-in person whose profile has no lens is routed to it | Keyboard and screen readers work, the interests list always matches the real hubs, and the lens column doubles as the marker for whether onboarding is finished | Accepted |
| 036 | Picking a role preselects a lens until the person chooses one themselves: developer to builder, researcher and professor to research, student and engineer keep their names; professor is self-declared and role_verified stays false | This closes the open question in ADR 024; the person can always override the lens, and the app cannot verify anyone because it has no permission to write role_verified | Accepted |
| 037 | The app waits at most 6 seconds for the profile after sign-in, then carries on to the contents page | A slow or failed profile read must never trap someone on a loading screen; the cost is that a person with a slow connection may skip onboarding until the next launch | Accepted |
| 038 | LensGrid is one set of 36 dots drawn in Canvas in cell units (12 wide, 3 high) that glides between four layouts when the lens changes: rows joined by lines for student, four outlined blocks for builder, a wavy linked chain for engineer, scattered dots for research | The lens becomes something you can see, not only a label; one fixed set of dots means a change of lens is just a slide, so nothing is added or removed; cell units keep it the same shape on every phone | Accepted |
| 039 | A move between lens shapes takes 0.9 seconds, starts from wherever the dots currently are if interrupted, reads its progress only while drawing, and has an animate flag that jumps straight to the new shape for reduced motion; the research scatter uses fixed positions, not the date | Quick taps never make the dots jump, the screen is not rebuilt every frame, and the scatter represents the lens, not the day | Accepted |
| 040 | The contents page shows the LensGrid for the person's chosen lens at the top, and falls back to the daily SonaGrid when no lens is loaded; the pattern at the bottom stays date-seeded | The lens becomes visible every time the app opens, a failed profile read never leaves a gap, and the daily pattern still marks each edition | Accepted |

## 7. Milestones

- [x] Project created and running on the emulator
- [x] Animated terminal-style splash screen
- [x] Manual-style contents page with animated transitions, resume bookmark and a version easter egg
- [ ] Beta-ready auth: confirm email back on, custom SMTP, password reset
- [x] Dark theme and design tokens
- [x] Navigation, Supabase auth and onboarding
- [ ] Ingestion pipeline, hubs and the Brief
- [ ] Lenses, AI summaries, threads and reactions
- [ ] Events, admin moderation and command palette
- [ ] Closed beta (14-day Google Play test)

Estimated total: 16-18 weeks (a draft that I will revisit now that web is out of v0.1).

## 8. Progress log

| Date | Update |
|---|---|
| 2026-10-21 | Defined scope, wrote README, PORTFOLIO and CONTRIBUTING; chose the name TSEBO |
| 2026-10-21 | Installed Android Studio, created the Kotlin Multiplatform project (Android + Desktop), first sample app running on the emulator |
| 2026-10-22 | Fixed Android Studio JDK/SDK settings; added animated TSEBO splash screen |
| 2026-10-23 | Revised the plan (v2): finite daily brief, lenses, Supabase-only backend, mobile first; updated the docs |
| 2026-11-06 | Built the manual-style contents page (staggered reveal, dotted leaders, animated splash-to-contents transition), a "resume where you left off" bookmark and a long-press version easter egg |
| 2026-11-08 | Moved all colours into one dark theme (`Theme.kt`) shared by the splash and contents screens |
| 2026-11-18 | Added a shared motion system (durations, easing, reveal and press effects) and animated the screen transitions |
| 2026-11-20 | Added a hub_summaries view so the app gets each hub with its item count in one request |
| 2026-11-20 | Connected the app to Supabase (supabase-kt, Ktor engines, keys read from local.properties) and replaced the placeholder hub lines with real data, including loading and error states |
| 2026-11-22 | Fixed the Android crash on startup by adding the Ktor CIO engine to androidMain, and wrapped Supabase client creation in runCatching so setup errors show the error state instead of crashing; the contents page now shows the four real hubs from Supabase |
| 2026-11-22 | Fixed desktopApp to build with App(config) by reading the Supabase keys from local.properties at startup; deleted the exposed secret key from Supabase |
| 2026-11-29 | Added PatternBand, a Canvas-drawn band of flowing waves and dots that drifts slowly, fades in when the screen appears and fades out at both edges, and placed it on the contents page; first step of the animated design direction, tested on a Samsung A13 |
| 2026-11-29 | Replaced the wave band with SonaGrid, a seeded dot-and-arc pattern whose tiles slowly rewire themselves, used at the top and bottom of the contents page; PatternBand.kt is kept but unused for now |
| 2026-11-29 | Added EditionSeed: the pattern seed now comes from today's date, so SonaGrid shows a different pattern every day; tested by temporarily offsetting the day on a Samsung A13, then removed the offset |
| 2026-12-09 | Added 003_profiles.sql: a profiles table linked to auth.users with Row Level Security, column-level update permissions, an updated_at trigger and a sign-up trigger that creates a skeleton profile with a random Sigil seed; tested in Supabase with a test user and removed the test user afterwards |
| 2026-12-10 | Added Supabase Auth to the client, with AuthRepository and AuthState, and a temporary session status line on the contents page; tested on a device: the app reports signed out, and the hubs and patterns still work; sign-in screens and the session-restore test are still to come |
| 2026-12-11 | Added sign-in and sign-up screens with real text fields (TerminalField), navigation that follows the session, and a sign-out link; tested on a Samsung A13: sign-in works and the session survives the app being swiped away; still to test: sign-up with a new email and its profile row, sign-out, airplane mode and the back gesture |
| 2026-12-15 | Added the Sigil (Sigil.kt) and ProfileRepository: after sign-in the contents page loads the person's own profile and shows a Sigil drawn from their random seed; tested on a Samsung A13:
| 2026-12-17 | Confirmed sign-up from the app on a Samsung A13 after replacing a stale install: the password-length hint and the passwords-do-not-match warning work, and a new account creates its profile row |
| 2026-12-21 | Added TileLock (TileLock.kt) to the sign-in screen: tiles lock into place as the password is typed and unlock as it is deleted; a failed sign-in shakes, scatters and reassembles the strip; tested on a Samsung A13: tiles lock as characters are typed, and a wrong password shakes and reassembles the strip |
| 2026-12-21 | Added onboarding (OnboardingScreen.kt): after sign-in, a person with no lens chooses a role, optional interests and a lens, and the app saves them to their profile; extended ProfileRepository and routing in App.kt; tested on a Samsung A13: the screen appears for an account with no lens, picking a role preselects the lens, saving writes role, lens and interests to profiles, the app opens on the contents page after saving and after being swiped away, and a second new account also gets onboarding; still to test: the grid on the contents page for the chosen lens, airplane mode with a saved session after onboarding, the message for an existing email on sign-up, and two accounts showing different Sigils |
| 2026-12-22 | Added LensGrid (LensGrid.kt) and put it on the onboarding screen: the dots form rows, blocks, a linked chain or a scatter as the lens is chosen and glide between shapes in 0.9 seconds; tested on a Samsung A13: all four shapes appear, switching quickly between lenses does not make the dots jump, and the motion is smooth; still to test: the grid on the contents page for the chosen lens, airplane mode with a saved session after onboarding, the message for an existing email on sign-up, and two accounts showing different Sigils |
| 2026-12-22 | Showed the person's lens on the contents page: LensGrid replaces the top pattern when a lens is loaded (profile.lens passed from App.kt to ContentsScreen.kt); tested on a Samsung A13 with a builder account: the four-block shape appears at the top next to the Sigil; still to test: the other three lenses on the contents page, airplane mode with a saved session after onboarding, the message for an existing email on sign-up, and two accounts showing different Sigils |

## 9. Screenshots and demo

![TSEBO splash screen](https://github.com/user-attachments/assets/f3421ca5-581f-40d7-9b2f-83514a5c2680)
![img.png](img.png)
![img_1.png](img_1.png)
![img_2.png](img_2.png)
![img_3.png](img_3.png)

## 10. Beta plan

Recruit by role, not by count:

| Group | Target |
|---|---|
| Students / juniors | 6-8 |
| Developers / engineers | 4-6 |
| Researchers | 3-4 |
| Professors | 1-2 |
| Event organiser | 1 |

Sources: university CS departments, local meetups (Johannesburg, Cape Town, Pretoria, Durban), bootcamps, Kotlin/Android communities and research groups. Feedback is recorded here weekly.

## 11. Results and metrics

*(Fill in: number of beta users, posts, events listed, feedback themes.)*

## 12. What I learned

**Where a dependency lives matters.** My first real run crashed with "Failed to find HTTP client engine". The cause was a `jvmMain` block nested inside `androidMain` in `shared/build.gradle.kts`, so the Ktor engine reached desktop but never Android. I now read build files by asking which target gets each line.

**Make setup failures into screens, not crashes.** The Supabase client was created while the screen was drawing, so any setup problem took the whole app down. Wrapping it in `runCatching` and routing the error into the existing error state with a retry made failures visible and recoverable.

**A secret that appears anywhere is compromised.** I once pasted a Supabase secret key into the app's config and it showed up in a screenshot. I deleted it in the dashboard the same day. Only the publishable key belongs in an app, and Row Level Security is what protects the data.

**Trust the compiler, not the editor.** Android Studio showed red marks that the real build did not. Running `gradlew :shared:compileKotlinJvm` in the terminal gave the true answer, and "Invalidate Caches" cleared the editor.

**The phone can run an old app.** After a failed build, my Samsung kept the previous version, so the screen I was testing no longer matched the code. I now build from the terminal first, and uninstall the app when something looks impossible.

**Databases enforce their own rules.** Setting a profile's lens to an empty string was refused by a check constraint, because empty text is not `NULL`. Column-level permissions also mean the app can only update the profile fields it is meant to touch, so it cannot mark itself as verified.

**Read the error before guessing.** I once thought sign-up was broken when I had actually opened onboarding. Reading what the screen really said would have saved a long detour.

**Design as engineering.** Every pattern is drawn in Canvas from a seed, with no images. Animation state is read only while drawing, so the screen is not rebuilt every frame, and decoration never replaces a real text field, so keyboards, autofill and screen readers keep working. Testing on a real Samsung A13 over USB was faster and more honest than the emulator.

**Writing it down.** Recording each decision as an ADR, and updating this file before every commit, made it easy to see what was proven and what was only assumed.

**What I would do differently.** Add automated tests earlier, test on the phone from the first commit, keep keys out of screenshots from day one, and treat "I saw a row in the database" as a clue, not a proof.

## 13. What's next

Events map, images, DMs, public iOS release, light mode, personalised ranking, extra hubs (including Game Dev), and a web (Wasm) pilot once the mobile app is solid.
