"""Structural regression checks for the transparency bug; Android visual testing is separate."""
from pathlib import Path

base = Path("app/src/main/java/com/tarek/tunedwidgets")
state = (base / "MediaState.java").read_text()
card = state.split("public static Bitmap buildWidgetGlassBackground", 1)[1].split(
    "public static Bitmap buildGlassClockBitmap", 1)[0]
assert "SwipeGlass.draws" not in card, "A live wallpaper must not hide the local backdrop"
assert "Bitmap.createBitmap(1, 1" not in card, "The card must not return an invisible placeholder"
assert "ArtworkProcessor.createLiquidGlassCardBitmap(" in card
for optic in ("getBlurRadius", "getGlassRefraction", "getGlassDispersion", "getGlassTint"):
    assert optic in card, f"Card ignores {optic}"
clock = state.split("public static Bitmap buildGlassClockBitmap", 1)[1].split(
    "private static void rebuildBitmaps", 1)[0]
assert "createLiquidGlassClockBitmap(\n                photo," in clock
assert "ClockGlassBounds.fitCenter" in clock
widgets = (base / "TunedGlassWidgets.java").read_text()
# Select the widget binding switch, not the provider/style lookup switches.
for style in ("CLOCK_GLASS_HORIZONTAL", "CLOCK_GLASS_VERTICAL"):
    case = widgets.split(f"case {style}: {{", 1)[1].split("break;", 1)[0]
    assert "android.R.color.transparent" in case, f"{style} must not have a card"
    assert "buildGlassClockBitmap" in case
    assert "buildWidgetGlassBackground" not in case
manifest = Path("app/src/main/AndroidManifest.xml").read_text()
assert ".WidgetUpgradeReceiver" in manifest and "MY_PACKAGE_REPLACED" in manifest
print("Local glass rendering / frameless clock / upgrade refresh contract: PASS")
