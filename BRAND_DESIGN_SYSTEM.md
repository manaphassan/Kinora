# Kinora brand guidelines

**Family life, in sync.** · **Keluarga Seiring, Hidup Teratur.**

Kinora helps families see what comes next and who needs to do it. Start with the [brand story](BRAND_STORY.md). These guidelines define the new identity; [the Android implementation reference](MASTER_DOCUMENTATION.md#-3-design-system) records the existing theme.

## Name and voice

Write **Kinora** in both languages. Use the tagline in the reader’s language on introductions and campaign material. Leave it off task screens, reminders and small icons. Use one name across parent and child experiences.

For caregivers, lead with the time, child and action. For children, use a concrete verb and recognise effort. Never compare siblings. If a time is estimated, say so. “In sync” describes the family’s routine, not cloud synchronisation or live tracking.

| Moment | Bahasa Melayu | English |
|---|---|---|
| Next pickup | 12:30 · Jemput Aina di SK | 12:30 · Pick up Aina at SK |
| Packing | Masukkan buku Sains ke dalam beg. | Pack your Science book. |
| Done | Beg dah siap. Syabas, Aina! | Bag packed. Well done, Aina! |
| Uncertain arrival | Anggaran tiba: 14:10 | Estimated arrival: 14:10 |
| Missing timetable | Belum ada jadual untuk Aina. Tambah kelas pertama. | No timetable for Aina yet. Add her first class. |

Use familiar Malaysian terms such as SK, SRA and tadika in local contexts. Explain abbreviations on first use for newcomers. Use fictional names in examples and screenshots.

## Symbol and wordmark

![Kinora logo in Deep Evergreen on Warm Ivory](brand/kinora-logo.svg)

Two dots represent people in a family. Their paths meet to form a **K**. The rounded ends carry through to the lettering.

- [Full logo](brand/kinora-logo.svg) — use this version with its Ivory background and built-in clear space for introductions.
- [Symbol](brand/kinora-symbol.svg) — transparent background for compact placements.
- [Wordmark](brand/kinora-wordmark.svg) — custom vector lettering on a transparent background. Do not retype it with the heading font.

The full SVG embeds both parts so it can be used offline. When changing a standalone asset, update its matching group in the full logo too.

- Place the symbol left of the title-case wordmark. Leave at least the height of the lowercase **o** clear on every side.
- Use Evergreen on Ivory, or Ivory on Evergreen. Use a solid single colour for monochrome reproduction. Never stretch, outline, add shadows or bake in the tagline.
- Below 96 dp of available width, use the symbol alone. Check it at 24 dp. For Android adaptive icons, keep essential artwork in the central 66 × 66 dp of the 108 × 108 dp canvas and test circular and rounded-square masks.

## Colour

Use broad quiet surfaces, one clear primary action and small areas of colour for things that need attention. Use the foreground and background pairs below, not individual swatches in isolation.

| Role | Background | Foreground |
|---|---|---|
| Light canvas | Warm Ivory `#FAF8F3` | Ink `#202D2A` |
| Light card | White `#FFFFFF` | Ink `#202D2A` |
| Primary action / next handoff | Deep Evergreen `#174C43` | Warm Ivory `#FAF8F3` |
| Selection / dark primary action | Fresh Mint `#BDEBD5` | Deep Evergreen `#174C43` |
| Preparation reminder | Soft Apricot `#FFB58A` | Ink `#202D2A` |
| Star reward | Sunshine `#F5C84C` | Ink `#202D2A` |
| Dark canvas | Ink `#202D2A` | Warm Ivory `#FAF8F3` |
| Dark card | Deep Evergreen `#174C43` | Warm Ivory `#FAF8F3` |

Keep subject codes (BM, BI, MT, SN) visible on timetable badges. Use an icon and a label for status, including delays and cancellations. Add a contrasting outline or checkmark for selection; a pastel fill alone is insufficient. Check normal text at 4.5:1 and large text, focus indicators and meaningful graphics at 3:1 or better against adjacent colours.

## Type and layout

Use **Plus Jakarta Sans** for new brand artwork and **Inter** for reading and interface text. Until a licensed heading font is bundled, use the app’s existing Space Grotesk headings and Inter body. Keep core text available offline.

| Use | Size / line height | Weight |
|---|---|---|
| Screen title | 28 / 36 sp | Bold |
| Next action or time | 20 / 28 sp | Semibold |
| Body and lists | 16 / 24 sp | Regular |
| Labels and metadata | 14 / 20 sp | Medium |

Use a 4 dp spacing grid, 16 dp screen margins, 12 dp card gaps and 16 dp card corners. Prefer flat surfaces, spacing and borders to raised shadows. Allow long names and translated labels to wrap. Keep touch targets at least 48 × 48 dp.

## One identity, two experiences

- **Caregiver:** On *Hari Ini*, show the next handoff first. If two children finish at once, show both names and locations. Keep details one tap away.
- **Child:** Show one manageable task at a time. Pair simple illustrations of familiar objects, such as a schoolbag or uniform, with text. Reserve Sunshine for earned stars. Don’t use animation as the only confirmation.
- **Before handoff:** Test both languages, large text, dark and light surfaces, reduced motion and screen-reader labels. Ask a caregiver who needs picking up next and a child what to pack. If either needs a colour key, revise the layout.
