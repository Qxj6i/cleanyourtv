# ONE embedded services — implementation notes

## Delivered in this revision
- Remote navigation sound toggle is persisted in launcher preferences and gates the D-pad navigation sound.
- ONE Remote is explicitly opt-in, binds an IPv4 listener, rejects non-private IPv4 peers (RFC1918 and link-local), uses a random six-digit in-memory PIN, constant-time PIN comparison, no-store responses, bounded headers and a small daemon thread. It exposes a phone web page with volume up/down only. Stop invalidates the PIN and closes the listener.
- ONE Prayer contains an offline solar-time calculation core with explicit coordinates/time-zone offset, Umm al-Qura and Muslim World League angle presets, Ramadan Umm al-Qura Isha interval, and Asr shadow factor. Unit tests cover ordering, Ramadan offset and invalid coordinates.

## Deliberate scope limits
This is not yet the full requested product. Remote trackpad, keyboard injection, HDMI/source, Sony controls, casting and translation actions are not implemented. Android does not permit arbitrary global key injection from a normal app; that requires a separately enabled, narrowly scoped accessibility bridge and an explicit security review.
Prayer alarms, location entry, high-latitude fallback policy and glass overlay are not implemented. The calculator is a core only, not a validated religious timetable or a scheduling service. Validate local authority conventions and coordinates before relying on results.
The current settings screen retains its existing layout and appends a service panel; it is not yet a complete two-column tvOS redesign. Existing Ambient Glow, Spring Scale and Volume HUD code was not replaced by this change.
The lightweight server runs in the app process and is not a foreground service. Android may stop it if the process is reclaimed. Do not expose it through port forwarding or public networks.
