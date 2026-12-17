# Matreshka 0.1.0
Functional hierarchy first: derive the initial cube tree from application functions, not screens. The AI chooses initial composition and visual defaults. Move, add or remove cubes without rewriting unrelated UI or business logic.
Cube is the sole public functional UI element. Stable unique names are independent of parent and position. Mat, Action, Data and Format are configuration types. A mat is optional; a button-only cube has no mat. Actions either invoke a named cube or run a background operation. Services remain independent of UI lifecycle.
Mats support window/fullscreen, size, position, color, transparency (0 opaque), collapse by deliberate title tap or menu control. Default order: title, button, data, children; configurable. Return restores caller state. Text shrinks before wrapping. Controls fill available width except checkbox/input/confirm row.


## Functional structure versus controls
Cube is a functional element, not a generic UI widget. Its Action button invokes another named cube or runs a background operation. Controls used to edit or display application data (dropdowns, selectors, sliders, specialized inputs, charts, images, video previews and local control buttons) belong in Cube.Data.Custom. Keep their state and business logic in the application. Do not extend Matreshka with a new public data type for every input/output widget; use Custom instead. Preserve the existing core API and derive cube nesting from functional structure, not from individual visual controls.

## Mat navigation control
Nested Mats support a built-in upper-right expand control, independent of title and functional Action. Mat.expandControl defaults to AUTO: show when measured expanded Mat height exceeds 75% of available screen height. ALWAYS forces display; NEVER hides it. A collapsed Mat retains its last measured expanded height; initially collapsed Mats are evaluated after first expansion. Restore is always available in fullscreen navigation. It opens the cube fullscreen; the upper-right restore control returns to the previous view. Root has no restore control. Title collapse remains independent. Do not add application Action buttons solely for fullscreen navigation.

## Unified Mat state
Mat.collapseControl uses AUTO (at least two collapsible immediate children), ALWAYS (at least one), or NEVER. Group control is visible only while the parent is expanded. If any immediate collapsible child is expanded, collapse all; otherwise expand all. Preserve deeper descendants' states. Fullscreen navigation forces the current Mat open without overwriting its previous collapsed state; restore returns to that state. All collapse controls share a state map keyed by unique Cube name. The current implementation retains this map during composition/navigation, not across activity recreation.

## Header controls layout
Place individual collapse, group collapse, and fullscreen/restore controls in that order at the right of the Mat header. Use centered 20 dp icons, 48 dp touch targets, uniform 2 dp strokes and color; absent controls occupy no space. Title remains independently clickable for collapse.

## Compact header controls
The right-hand header displays one overflow icon when at least one Mat operation is available. Its dropdown contains only available control icons, without visible text labels; retain accessibility descriptions. Keep the existing operation order and state rules. Close the menu on selection. This replaces the previous inline header control group.

## Floating menu appearance
Library-owned floating menus use the shared 10 dp corner radius, the owning Mat background lightened by 30% toward white (opaque, without tonal tint), 6 dp shadow, and a horizontal row opening to the left of the overflow icon, vertically centered with a small gap (subject to viewport bounds). Keep icon-only Mat controls and accessible descriptions. Application Custom controls remain application-owned.

## Inherited design context
LocalCubeStyle exposes CubeStyle to Cube.Data.Custom and nested cubes. The owning Mat supplies backgroundColor; a cube without Mat inherits its ancestor background. The context exposes contentColor, cornerRadius (10 dp), shape, shadowElevation (6 dp), textAlignment (Start by default, following Cube.Format.align), popupGap (8 dp), and popupDirection (DOWN by default). These are design parameters, not new functional controls. Custom composables explicitly consume these values; the library does not automatically restyle arbitrary Compose widgets. Selection menus should match their anchor width, align text to Start, open downward when space permits and upward otherwise. Mat navigation menus retain their leftward horizontal layout. Direction is a design hint; custom components must implement positioning themselves.

## Relative surface colors
An unspecified Mat color defaults to its parent's effective background mixed 30% toward white; root falls back to the theme surface. Explicit Mat colors override this default. Cubes without a Mat inherit unchanged. CubeStyle.childBackgroundColor exposes the same 30% mix for custom floating surfaces and selection menus. Library-owned control popups use this derived color. This replaces exact background matching; do not simulate lightening through transparency.

## Unified control surfaces
CubeStyle.surfaceColor is the standard background for independent control surfaces: inputs, selectors, preview panels and floating menus. It equals childBackgroundColor (30% toward white from the owning Mat). A selector and its dropdown use the same owning style and surfaceColor, without applying the lightening twice. Stationary controls do not require a shadow; floating controls use shadowElevation. Custom widgets explicitly consume the inherited style. Explicit developer overrides remain possible.

## Light and dark appearance

Theme is a library-level design context, not a Cube function. Wrap the application tree with `MatreshkaTheme(dark = enabled) { rootCube.Show() }`. Changes to `enabled` recompose colors without recreating the application's business services or changing the functional Cube tree.

The wrapper supplies Material 3 colors to controls and a consistent background/content color. Cubes with unspecified Mat colors inherit these theme colors; explicit Mat colors always take precedence. In light mode, inherited child surfaces continue to lighten 30% toward white. In dark mode, inherited child surfaces lighten only 9% to preserve a dark visual hierarchy and readable floating menus. Built-in header/navigation icons use theme-aware contrast. Custom widgets can consume `LocalCubeStyle.current` and Material 3 colors as before.

The Matreshka library does not persist the user's choice: the application owns the dark-mode setting and may store or export it with its own configuration.

## Scroll takes priority over title gestures

Vertical drags belong to the root scrolling container, including drags that begin on a Cube header. Do not attach a competing vertical-drag handler or call change.consume() on Mat titles. A deliberate tap still toggles collapse using Compose clickable; its standard touch slop cancels clicks when the parent recognizes a scroll. The overflow menu remains an explicit alternative for collapsing/expanding. Swipe-to-collapse on the title is intentionally disabled: it previously intercepted scroll and could produce accidental toggles. This rule applies to all apps using Matreshka and should not be duplicated in application business code.