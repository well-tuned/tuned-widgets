# Tuned Widgets 1.22.0
Version code 26. Android 8.0+; optical live wallpaper rendering requires Android 13+.

- Added Vinyl Bar: a 4-column x 1-row compact spinning album disc player with previous/next controls, disc tap Play/Pause, and live progress.
- Frameless horizontal and vertical Liquid Glass clocks: the digits themselves refract the wallpaper, without a card behind them. Existing font, size and spacing controls remain.
- Version 2 signature-protected wallpaper protocol transmits the real glyph alpha mask and widget bounds; a compatible photo-mode Wallpaper Manager draws the optical shapes during launcher swipes.
- Local widget bitmaps remain active when the renderer is unavailable, including older Android versions, static/video wallpapers, or when accessibility bounds are unavailable.
- Uses the existing shared release certificate and supports in-place upgrades from 1.21.1.

Install together with Tuned Wallpaper Manager 1.10.0 for live photo mode. Device/launcher verification (especially HyperOS swipe and animation timing) remains recommended.
