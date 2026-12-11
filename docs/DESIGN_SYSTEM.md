# Design system

Phase 2 will publish the component demo and verify color contrast. The fallback PSE tokens are below. Sample `brand-600` from the approved logo once supplied and verify text against its actual background.

| Token | Value |
| --- | --- |
| Brand 900 / 700 / 600 | `#0B2A5B` / `#12489A` / `#1B5CB8` |
| Brand 100 / 50 | `#DCE9F9` / `#F2F7FD` |
| Text / muted / border | `#0F172A` / `#475569` / `#D5DEEA` |
| Pending text / background | `#92400E` / `#FEF3C7` |
| Approved text / background | `#065F46` / `#D1FAE5` |
| Rejected text / background | `#B91C1C` / `#FEE2E2` |

Use Inter and Noto Sans Khmer with `next/font`, 16px body text and a 1.6 line height. Khmer text uses a 1.8 line height, no letter spacing or uppercase transform, and wraps anywhere.

Use a 4px spacing grid, a 1152px public content maximum, 12px cards, and controls at least 40px high or 44px on touch. Give interactive controls a visible focus ring. Status and stock indicators use words and icons in addition to color.

The shared components will cover badges, dialogs, forms, tables, toasts, skeletons and empty and error states. The admin sidebar becomes a drawer below the large breakpoint, and tables stay usable on narrow screens.

## Current implementation

The four-card public portal uses the fallback tokens above. Inter and Noto Sans Khmer are bundled as local font files through `next/font/local` because the build environment could not retrieve the Google Fonts copies. Typography and focus rules live in `frontend/app/globals.css`. The approved logo and full component demo are pending.
