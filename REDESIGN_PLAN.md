# Kinora Malaysia redesign — Hari Ini

Follow the [Kinora guidelines](BRAND_DESIGN_SYSTEM.md) for hierarchy, illustrations and BM/EN copy. Use the shared Kinora theme tokens rather than hardcoded colours.

A parent opening Kinora should see **who needs to be where next, at what time, and what to pack** without switching between siblings.

## First slice: family overview on the existing dashboard

`MainActivity.kt` starts at `Screen.DASHBOARD` and already passes all students to `feature/dashboard/TodayDashboardScreen.kt`. Today, `DashboardViewModel.kt` follows `selectedStudent`, so the hero highlights one child’s lesson. Keep that detail; put family logistics first. Paths below are relative to `app/src/main/java/my/slotify/app/`.

1. **Build the family timeline.** In `DashboardViewModel`, combine `StudentRepository.students` with `StudentRepository.sessions` and `slotsForDay` per child. Match by student and session IDs, not nickname or school type. Use `rememberNow`, `SchoolDay` and `TimeOfDay` to refresh at time and date boundaries. Keep lesson-level `SlotStates` separate.
2. **Lead with the earliest pending action.** Show a compact summary, then one row per child with school, class, session range and text status. Example: **12:30 · Ambil Aina di SK → 14:00 · Hantar Aina ke SRA**. Before a session show *Hantar*; during it show *Ambil* at dismissal; after it advance to the next session or *Selesai*. Keep simultaneous sibling actions visible. Use actual times for reversed shifts, integrated schools and tadika; never assume SK comes first or claim a van has arrived.
3. **Show illustrated Persediaan.** Pair small local uniform and schoolbag drawings with readable labels: *Pakaian hari ini* from `AttireGuide` (a guide, not school policy), and *Beg untuk Isnin* using `SchoolDay.nextSchoolDate` and that child’s next-day subjects. Reuse `SchoolBagPackDialog` and `SchoolBagHelper`; keep packing and rewards per child, not per session. Use existing `SlotifyColors`, BM/EN `DashboardStrings`, and labelled 48 dp targets. Illustrations must not carry meaning alone.
4. **Retain child details.** Tap a row to call `onSelectStudent` and reveal the existing lesson hero, timetable, homework, exams, focus, rewards and calendar. Wait for the matching student ID before enabling writes or opening the bag. Back returns to the family list. Keep the selected child’s balance clearly attributed, not presented as a family total.

**Scope:** Compose dashboard and local read models only. Preserve Room, profiles, navigation destinations, reward rules and offline use. No new tracking, permissions, alarms or backend.

## Acceptance criteria

- [ ] Two siblings and a dual-session child are visible without switching profiles. At start and dismissal the next action changes; equal times show both children. A full-day child has no invented midday handoff.
- [ ] Validate Friday dismissal against the session start and scheduled lessons: `SchoolSessionEntity.fridayEndTime` defaults to `11:30`. Reject conflicting defaults; use a valid regular end or show *Semak jadual*. Distinguish loading, no profiles, missing timetable and weekend; never infer a pickup from missing data.
- [ ] Friday and weekend preparation names Monday under current `SchoolDay` rules. Packing for one child leaves siblings unchanged and reopening does not award twice. Child details and timetable still open for the intended child.
- [ ] BM and English remain readable on a narrow phone at large font size. TalkBack announces child, action, time and preparation status without relying on colour or artwork.

## Validation before shipping

Add fixed-clock JVM cases beside `SchoolTimeTest` and `SlotStatesTest` for boundaries, reversed sessions, Friday conflicts, ties and midnight. Extend `SlotifyStringsTest` for both languages. Run `./gradlew -PslotifyProfile=demo testDebugUnitTest lintDebug assembleRelease`. On an offline emulator, walk through sibling selection, packing, Back and relaunch; verify the checklist above. Ask a Malaysian caregiver to identify the next two handoffs and tomorrow’s bag without prompting.

## Second slice: Jadual and Jemput

- `core/time/SessionWindow.kt` resolves the same school hours for the dashboard, day timetable and pickup list, including Friday overrides. Missing or contradictory times need review, not a guessed dismissal.
- **Jadual:** daily groups show overlaps and gaps. Weekly editing stays session-specific. Preparation uses the next school day and only real lessons requiring books.
- **Jemput:** show all of today's scheduled dismissals, including unconfirmed past times. Assignment, manual confirmation and undo are parent-only. The local record is keyed by school session and scoped to one date. No caregiver is notified. Opening the map is optional; a simulated route cannot confirm collection.
- **Device checks remaining:** in both languages verify tied times, long names, assigning and undoing a pickup, switching parents and returning from the map with location permission denied. Use fictional data for screenshots.

## Follow-ups

1. **Takwim and attire:** reconcile `SchoolDay` with state-specific school weeks and holidays; support school-specific uniform overrides before treating guidance as definitive.
2. **Reminders:** keep widgets and notifications generic outside the PIN boundary.
