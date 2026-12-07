# Design references

Copies of the screens in the "XO — Core screens" canvas (https://claude.ai/artifact/LNYhd3ZmHjAKbyzexLvoHa), taken on 2026-11-25 and refreshed on 2026-11-26 (solid shadows on secondary buttons) and 2026-11-30 (app icon and splash). Each file is a self-contained HTML mockup with the exact colors, sizes, spacing and copy. The canvas is the source of truth; refresh these copies when it changes.

Only screens in scope for the 7 December delivery are copied. Of the three app icon options in the canvas, only the chosen one (A, blue) is copied. Google sign-in, profile confirmation, ranking, out-of-match invites and the "M3 test" variants are left out (see "Fica para depois" in `docs/SPEC.md`).

## Scope notes

Some in-scope mockups still show elements of deferred features. Do not implement them:

- "Continue with Google", "Link Google", "Link Google to earn rating" and the Terms line under it
- Ratings ("Rating 1180") and the Ranking tab or sidebar entry
- Online player count on Home (`[N] online`) until the server exists
- The "First move" group in Create room: X always moves first, so the host's piece choice already decides who starts

The app shows no "Guest · Unrated" badge, the ONLINE label on the Quick match card, or "vs" before Bot.

## Files

| Prefix | Platform |
| --- | --- |
| `Main`, `M-*`, `F-*` | Android (390×844) |
| `W-*`, `WF-*`, `WC-*` | Web (fluid, drawn at 1440×900) |
| `C-*` | Shared component |
| `L-*` | App icon (512×512) |

| Screen | Android | Web |
| --- | --- | --- |
| Sign in (guest) | `Main.dc.html` | `W-Login.dc.html` |
| Home | `M-Home.dc.html` | `W-Home.dc.html` |
| Match | `M-Match.dc.html` | `W-Match.dc.html` |
| Match end | `M-End.dc.html` | `W-End.dc.html` |
| Sidebar | - | `WC-Sidebar.dc.html` |
| Splash / loading | `F-Splash.dc.html` | `WF-Splash.dc.html` |
| App icon | `L-IconA.dc.html` | `L-IconA.dc.html` (favicon) |
| Rematch notification | `C-Invite.dc.html` | `C-Invite.dc.html` |
| vs Bot setup | `F-Bot.dc.html` | `WF-Bot.dc.html` |
| Local setup | `F-LocalSetup.dc.html` | `WF-LocalSetup.dc.html` |
| Local match | `F-LocalMatch.dc.html` | `WF-LocalMatch.dc.html` |
| Local end | `F-LocalEnd.dc.html` | `WF-LocalEnd.dc.html` |
| Quick match searching | `F-Search.dc.html` | `WF-Search.dc.html` |
| Match found | `F-Found.dc.html` | `WF-Found.dc.html` |
| Opponent disconnected | `F-Disconnect.dc.html` | `WF-Disconnect.dc.html` |
| Create room | `F-CreateRoom.dc.html` | `WF-CreateRoom.dc.html` |
| Room waiting (host) | `F-Room.dc.html` | `WF-Room.dc.html` |
| Opponent joined (host) | `F-RoomReady.dc.html` | `WF-RoomReady.dc.html` |
| Room joined (guest) | `F-RoomGuest.dc.html` | `WF-RoomGuest.dc.html` |
| Join with code | `F-JoinCode.dc.html` | `WF-JoinCode.dc.html` |
| Profile | `F-Profile.dc.html` | `WF-Profile.dc.html` |
| Settings | `F-Settings.dc.html` | `WF-Settings.dc.html` |
