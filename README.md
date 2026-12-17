# Matreshka

**Matreshka** is a reusable Android Jetpack Compose UI library for arranging application functions as nested **Cubes**.

The central rule: **functional structure determines the Cube hierarchy**. A Cube represents an application function, not a generic widget. Build the hierarchy from the functional specification; move, add, or remove Cubes together with their functions.

## Demo screenshots

Real screenshots from the bundled `demo` Android app, captured on the Pixel 9 Pro emulator.

| Initial screen | Map (light) | Controls (dark) | Cube tools |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/01-main.png" alt="Two collapsed cubes with built-in overflow controls" width="225"> | <img src="docs/screenshots/02-map.png" alt="Map cube in light theme" width="225"> | <img src="docs/screenshots/03-controls.png" alt="Controls cube in dark theme" width="225"> | <img src="docs/screenshots/04-cube-tools.png" alt="Mat tools popup anchored inside the primary button" width="225"> |

Both cubes start collapsed to their primary buttons. Each primary button and its three-dot menu share one rounded header; the menu is a native Mat control, not application content. Floating tool cells are intentionally smaller than the 1H header (6S = 3H/4), so the overlapping popup remains visibly separate. Open either cube to explore its content and switch its theme independently. The map is an offline illustration; the controls include an input, action button, image and working sliders.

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