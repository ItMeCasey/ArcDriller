# Arc Driller listing kit: CurseForge

| Field | CurseForge |
|---|---|
| Project ID | not created yet (goes in `.github/scripts/publish_curseforge.py`) |
| Name | Arc Driller |
| Slug / URL | `arc-driller` |
| Mod id | `arcdriller` |
| Icon / logo | `icon/icon_512.png` |
| Class | Mods |
| Main category | Technology (also: Energy) |
| Loader | NeoForge |
| Game versions | Minecraft 26.3 |
| Environment | Client and Server |
| Required dependency | Barely Core (`barelycore`) |
| License | MIT |
| Source / Issues | https://github.com/ItMeCasey/ArcDriller and `/issues` |
| Wiki | https://itmecasey.com/wiki/arcdriller/ (not built yet) |

### One-line description

> A handheld drill for NeoForge that mines with an electric arc, pulls the drops back to you, and recharges in its own dock.

### Gallery

| File | Use |
|---|---|
| `banners/features.png` | First gallery image |
| `banners/gallery.png` | The ten augments |
| `banners/shot_beam.png` | In-game: the arc and the drill |
| `banners/shot_machines.png` | In-game: the Charging Station and Assembly Table |
| `banners/shot_screens.png` | In-game: the table and settings screens |
| `banners/social.png` | GitHub social preview |
| `banners/banner.png` | Top of the description |
| `banners/h_*.png` | Section headers |

Rebuild: `python branding/source/make_icon.py` (the logo, from the drill's model), `python branding/source/make_shots.py`
(from the frames of `python scripts/client_tour.py` and `client_tour.py ui`), `python branding/source/render_banners.py`.

The description is in [`curseforge/DESCRIPTION.md`](../curseforge/DESCRIPTION.md); paste it with the type set to **Markdown**.
Its images load from GitHub, so `branding/` has to be pushed first.
