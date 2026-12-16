# Matreshka 0.1.0
Functional hierarchy first: derive the initial cube tree from application functions, not screens. The AI chooses initial composition and visual defaults. Move, add or remove cubes without rewriting unrelated UI or business logic.
Cube is the sole public functional UI element. Stable unique names are independent of parent and position. Mat, Action, Data and Format are configuration types. A mat is optional; a button-only cube has no mat. Actions either invoke a named cube or run a background operation. Services remain independent of UI lifecycle.
Mats support window/fullscreen, size, position, color, transparency (0 opaque), collapse by tap/swipe. Default order: title, button, data, children; configurable. Return restores caller state. Text shrinks before wrapping. Controls fill available width except checkbox/input/confirm row.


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
Library-owned floating menus use the shared 10 dp corner radius, neutral Material surface color without tonal tint, 6 dp shadow, and anchor offset of -16 dp horizontally and +8 dp vertically (subject to viewport bounds). Keep icon-only Mat controls and accessible descriptions. Application Custom controls remain application-owned.
