# Matreshka

**Matreshka** is a reusable Android Jetpack Compose UI library for arranging application functions as nested **Cubes**.

The central rule: **functional structure determines the Cube hierarchy**. A Cube represents an application function, not a generic widget. Build the hierarchy from the functional specification; move, add, or remove Cubes together with their functions.

## Demo screenshots

Real screenshots from the bundled `demo` Android app, captured on the Pixel 9 Pro emulator.

| Both cubes В· light | Both cubes В· dark | Cube tools В· light | Cube tools В· dark |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/01-main.webp" alt="Both cubes expanded with light themes and the compact Controls tool menu" width="225"> | <img src="docs/screenshots/02-map.webp" alt="Both cubes expanded with dark themes and the compact Controls tool menu" width="225"> | <img src="docs/screenshots/03-controls.webp" alt="Light theme with Map collapsed, Controls expanded, and Map cube tools open" width="225"> | <img src="docs/screenshots/04-cube-tools.webp" alt="Dark map expanded, Controls collapsed, and Controls cube tools open" width="225"> |

The demo starts with both cubes collapsed to their primary buttons. The supplied screenshots show manually expanded light/dark variants and cube-tool menus. Each primary button and its three-dot menu share one rounded header; the menu is a native Mat control, not application content. Floating tool cells are intentionally smaller than the 1H header (6S = 3H/4), so the overlapping popup remains visibly separate. Open either cube to explore its content and switch its theme independently. The map is an offline illustration; the controls include an input, action button, image and working sliders.

## Repository

- `library/` — reusable library (`com.matreshka.library`).
- `demo/` — Android demonstration app.
- `MAN.md` — detailed design and interaction rules.
- `AGENTS.md` — development instructions.

## Main concepts

- `Cube(name = ...)` — functional element with a stable, unique name.
- Optional `Cube.Mat` — styled container with collapse and fullscreen navigation.
- Optional `Cube.Action` — navigate to a named Cube or run a background action.
- `Cube.Data` — label, input, confirmation or custom Compose UI.
- `MatreshkaTheme(dark = ...)` — consistent light/dark styling; the host app stores this preference.

### Example

```kotlin
import androidx.compose.runtime.Composable
import com.matreshka.library.Cube
import com.matreshka.library.MatreshkaTheme

val root = Cube(
    name = "root",
    title = "My application",
    mat = Cube.Mat(),
    children = listOf(
        Cube(
            name = "status",
            title = "Status",
            mat = Cube.Mat(collapsible = true),
            data = listOf(Cube.Data.Label(value = { "Ready" }))
        )
    )
)

@Composable
fun AppContent() {
    MatreshkaTheme(dark = false) { root.Show() }
}
```

**Gestures:** vertical swipes scroll the screen, including over Cube titles. Tapping a collapsible title toggles it; the three-dot menu also offers explicit controls. A swipe on the title never collapses the Cube.

## Build and use

Open this repository in Android Studio and run the `demo` module. Alternatively:

```powershell
.\gradlew.bat :demo:assembleDebug
```

The library requires Android API 26 or newer, with an Android SDK/Gradle setup supporting the versions configured in the project.

To use the library from a sibling Android Studio project, add this to the consuming app's `settings.gradle.kts`:

```kotlin
include(":library")
project(":library").projectDir = file("../Matreshka/library")
```

Then add `implementation(project(":library"))` to that app's module dependencies. If the consuming project already defines a module called `library`, choose a different project alias.

## Status

**0.1.0 — experimental.** The library is currently consumed directly from source, not published to Maven Central. See [MAN.md](MAN.md) for the complete behavioral contract. APIs may evolve during real-device testing.
Custom action styling: use the optional "CustomActionButton" helper inside Cube.Data.Custom; visible height is 70% of the primary Cube Action (touch allocation at least 48 dp).

## Global navigation mode

Configure the interface normally, hide unnecessary items and leave edit mode. Enable **Open cubes in separate windows** in General settings to navigate nested Mats as separate screens rather than expanding the parent scroll. Back returns to the previous view. The global preference persists with LayoutState JSON; turn it off to restore ordinary inline expansion.
