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
| `gallery/*.png` | Gallery pictures from Diorama, with titles and descriptions in `gallery/gallery.json` |
| `branding/banners/shot_beam.png` | In-game: the arc |
| `branding/banners/shot_machines.png` | In-game: the dock, the table and the drill |
| `branding/banners/shot_screens.png` | In-game: the screens |
| `branding/banners/social.png` | GitHub social preview |
| `branding/banners/banner.png` | Top of the description |
| `branding/banners/h_*.png` | Section headers |

Gallery pictures: in `Diorama`, `node render.mjs arcdriller --gallery`.

Rebuild: `python branding/source/make_icon.py` (the logo, from the drill's model), `python branding/source/make_shots.py`
(from the frames of `python scripts/client_tour.py` and `client_tour.py ui`), `python branding/source/render_banners.py`.

The description is in [`curseforge/DESCRIPTION.md`](../curseforge/DESCRIPTION.md); paste it with the type set to **Markdown**.
Its images load from GitHub, so `branding/` has to be pushed first.
