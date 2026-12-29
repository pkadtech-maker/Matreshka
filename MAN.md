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
The right-hand Mat header contains one three-dot overflow trigger. Its popup orders collapse, group collapse, and fullscreen/restore operations. Icons are centered 20 dp; the header overflow trigger occupies 1H, while floating popup cells use 6S. Absent operations do not occupy space. Title remains independently clickable for collapse. Both regular and primary titles show a filled triangle before the overflow menu whenever the title can toggle the Mat. It points down when collapsed and up when expanded. The triangle shares the title tap target and is hidden during forced fullscreen expansion.

## Compact header controls
The right-hand header displays one overflow icon when at least one Mat operation is available, including while collapsed to a primary button. Its dropdown contains only available control icons, without visible text labels; retain accessibility descriptions. Keep the existing operation order and state rules. Close the menu on selection. This replaces the previous inline header control group.

## Floating menu appearance
Library-owned floating menus use the shared 10 dp corner radius, the owning Mat background lightened by 30% toward white (opaque, without tonal tint), 6 dp shadow, and a horizontal row opening to the left of the overflow icon, vertically centered with a small gap (subject to viewport bounds). Keep icon-only Mat controls and accessible descriptions. Application Custom controls remain application-owned.

## Inherited design context
LocalCubeStyle exposes CubeStyle to Cube.Data.Custom and nested cubes. The owning Mat supplies backgroundColor; a cube without Mat inherits its ancestor background. The context exposes contentColor, cornerRadius (10 dp), shape, shadowElevation (6 dp), textAlignment (Start by default, following Cube.Format.align), popupGap (S = H/8), and popupDirection (DOWN by default). These are design parameters, not new functional controls. Custom composables explicitly consume these values; the library does not automatically restyle arbitrary Compose widgets. Selection menus should match their anchor width, align text to Start, open downward when space permits and upward otherwise. Mat navigation menus retain their leftward horizontal layout. Direction is a design hint; custom components must implement positioning themselves.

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

## Independent Mat appearance and primary-button collapse

Mat.dark is nullable: null inherits the surrounding theme, true or false selects a local dark or light theme for that Mat and its rendered descendants. The application owns the selection. Mat.collapseToButton renders the Mat title (or name) as its primary expand/collapse button instead of a text header. Set initiallyExpanded=false for a button-only initial presentation. This is a Mat navigation operation, not a Cube.Action; the functional Action contract is unchanged. The overflow menu remains available when collapsed to a button. It contains expand/collapse and any enabled fullscreen/restore operation. Fullscreen navigation still restores the previous state.


## Modular vertical sizing (mandatory)

Use one shared height module H for the entire application, across all Cubes, nesting levels and light/dark themes. Default H = 56 dp; MatreshkaTheme scales H uniformly for larger system font sizes (above 1.3x). Read H from LocalCubeStyle.current.rowHeight; use LocalCubeStyle.current.heightFor(N) for positive integer N. Do not invent per-widget heights.

- A standard single-row control (primary Cube Action button, single-line input, selector, switch/checkbox row, slider row, header) occupies 1H. A local Custom action button is the explicit exception: its visible height is 0.70H (39.2 dp at H=56 dp), using CubeStyle.customActionHeight or CustomActionButton. Keep a minimum 48 dp touch allocation, retain readable labels and theme colors; the surrounding mixed control row remains on the H grid. Standalone buttons fill available width; paired buttons use the width assigned by their row. Align neighboring controls vertically at their centers. Small glyphs and switch tracks retain their intrinsic appearance within the row.
- Multi-line content, images, maps, charts, video and other larger content use N*H (2H, 3H, 4H, ...). Dynamic resizing snaps to whole modules; preserve media aspect ratio inside its allocated area.
- Round growing text/content up to the next whole module rather than clipping text. Accessibility and available viewport constraints take precedence when necessary.
- Inter-element spacing, padding, icon artwork, Mat window dimensions and full-screen layout are separate from element height; do not round the entire Mat to H.
- Custom content explicitly consumes the inherited height module just as it consumes shape and colors. Arbitrary custom widgets are not automatically resized by the library. Review actual visible control heights, not only touch bounds.

## Modular spacing (mandatory)

Use a single spacing module S = H / 8 for every Matreshka application. With H = 56 dp, S = 7 dp. Read S from LocalCubeStyle.current.spacingUnit and use LocalCubeStyle.current.spaceFor(N) with a nonnegative integer N. Theme changes and cube nesting must not change the shared spacing grid. Larger system fonts scale H and S together.

- 1S: standard gap between neighboring controls, ordinary internal/content padding and icon-to-label gap.
- 2S: separation between logical groups and optional larger container padding.
- 3S and higher: permitted only when deliberate functional grouping requires it. Do not choose arbitrary unrelated dp values for visible UI gaps.
- Use the same S for horizontal and vertical padding unless functional layout needs an integral multiple.
- Popup and dropdown offsets use the spacing grid. Spacing does not change the standard H, the physical size of icon artwork, or the intrinsic size of slider thumbs and switch tracks.
- Multi-line text must not be clipped: expand the row height by whole H units when necessary. Accessibility and narrow viewports override strict visual uniformity if needed.
- Cube.Data.Custom must explicitly consume LocalCubeStyle.current.spaceFor(N); the library cannot automatically enforce spacing within arbitrary custom Compose widgets.
- Visually inspect both themes, collapsed and expanded Mats, the overflow popup, scroll behavior, and the left/right content bounds on an actual device or emulator.
## Mat tool ownership and unified primary header (mandatory)

The three-dot overflow and its operations are intrinsic Mat navigation controls owned by the Cube, never Cube.Data.Custom and never an application-specific control. With Mat.collapseToButton=true, the primary title button and the overflow trigger are drawn inside one continuous rounded, themed header surface. The left title region toggles this cube's expansion; the right overflow region opens only this cube's tool menu. Do not place a second separate menu button beside the primary button or add an extra gutter/background between them. Theme and height/spacing modules apply to both regions. The popup floats to the left of the overflow trigger above the owning Mat; it contains only the applicable cube operations, including expand/collapse and fullscreen/restore. The primary header stays visually unified in both expanded and collapsed states, light and dark themes.
## Compact floating Mat tools (mandatory)

The floating Mat tools popup is NOT a standard 1H application row. To maintain contrast with its owning primary button, its visible tool cells use 6S = 3H/4 (42 dp at default H=56 dp), while the owning button/header remains 1H. This is still on the same dimensional grid: popup cells are integer multiples of S, not arbitrary dp sizes. Popup artwork keeps its centered intrinsic size (20 dp), and Compose/Android must retain adequate interactive touch target expansion for accessibility. Never shrink standard Cube buttons, text fields, sliders or switch rows to the popup size. The popup remains a visually distinct overlay, with its own shadow/background/corners, positioned to the left of the owning three-dot button.
## Visual scale hierarchy for overlays (mandatory)

When one UI surface floats over or immediately adjacent to another, the visible sizes must communicate their different roles. If an overlay and the underlying header have the same height and nearly aligned edges, they may look like a single merged control even if their colors, elevation and corners differ. Do not rely on background or shadow alone to establish the hierarchy.

- In-flow Cube controls use H as defined in Modular vertical sizing. The primary Cube header is always 1H.
- Floating Mat tool cells are visually smaller: 6S = 0.75H (42 dp vs. a 56 dp header at default font scale). This size is on the same grid; it is not a new arbitrary constant. Keep the popup's intrinsic icon artwork centered and unchanged.
- Other overlay types (menus, selectors, inspectors, tool palettes) must use their own intentional, grid-aligned scale. Do not automatically copy the anchor's H. Where the overlay crosses its anchor, avoid visually coincident top/bottom edges and near-identical rectangular footprints. Select an appropriate smaller/larger modular size based on content and purpose rather than always using 0.75H.
- Keep the overlay visually independent (rounded surface, elevation, proper contrast and S-based gap where applicable), while its behavior and ownership remain attached to the owning Cube/Mat. A popup may overlap an element without becoming part of that element's geometry.
- Distinguish the drawn size from the accessible touch target: shrinking the visible popup cells must not make the actions difficult to select. Follow platform touch-target requirements and preserve text/controls under large font and display scaling.
- Test overlapping panels in light and dark themes, expanded/collapsed states and on different viewport sizes. Compare the visible panel outline against the anchor rather than checking only the measured touch bounds. Capture a popup-open screenshot for regression tests.


## User interface layout editor

The functional Cube tree remains application-defined. A user may change only its presentation: the order and visibility of sibling Cubes under the same parent, and the order and visibility of separate Data entries on the same Mat. Reordering may not change parent, move Data to another Mat, mix Data with child Cubes, or move business logic. The title, Action, and intrinsic Mat navigation controls remain owned by the Cube.

- Cube and Cube.Data have `visible` (default true) and `editable` (default true). `editable=false` protects essential entry points, especially General settings and the editor switch. The root and an explicit Action target remain accessible.
- Each editable Data entry should have a stable, unique `name` within its owning Cube. An unnamed legacy entry uses its original list index; do not use that fallback for new editable controls. A Custom lambda is one Data item; it must be split into separate named Custom entries if its controls need independent visibility or ordering.
- The application owns a `Cube.LayoutState(initialJson, onChanged)` instance. Pass it to `root.Show(layout)`. Provide an Edit interface switch inside an always-visible General settings Cube; set `layout.editing` to enter/exit edit mode. Save the JSON returned by the callback locally. `layout.reset()` restores the library-defined order and visibility without resetting business data.
- In edit mode, each editable Cube and Data entry displays a separate compact toolbar above its content: half-size visibility switch and up/down arrow artwork (50% of normal size), with visible tool cells of 4S = 0.5H and at least 48 dp touch allocation. Ordinary application controls stay 1H. Each click moves the item by one sibling position; arrows are disabled at group boundaries. Hidden editable entries remain present and dimmed. The toolbar preserves the full content width even for nested Cubes. All vertical drags scroll; there is no drag-to-reorder handler.
- Exiting edit mode removes editor controls and hides entries whose visibility is off. Hiding an element never calls its Action, stops a service, or changes application state. Independent application/business state must reside outside Custom composition. Preserve a separate, visible status/control path for active safety-relevant operations.
- The same stable identifiers are used for runtime and persisted presentation; removed items are ignored and newly introduced items appear in their declared order. The layout is presentation-only, not part of a camera/session or business settings backup unless the application explicitly implements that policy.
- Applications that include the layout in a portable backup must store layout.serialize() as a JSON object, validate it with Cube.LayoutState.validate(json) before restoring business data, and call layout.restore(json) only after a successful import. Restore replaces presentation state, exits edit mode, and invokes onChanged. Legacy backups without a layout must leave the current layout intact.

## Global separate-window mode

Use the protected General settings switch "Open cubes in separate windows" to change the entire interface after configuring visibility and order. `Cube.LayoutState.openInWindow` defaults to false; `layout.setWindowMode(value)` persists it with the layout JSON. When enabled, nested Mats display a single header with a right-pointing chevron; tapping it opens that Cube in the existing navigation stack, with its own scrolling. Back returns to the parent and preserves its previous scroll and expansion state. The root and matless functional actions retain their normal behavior. The three-dot tool menu remains available. Inline group expand/collapse does not apply to separate-window launchers.

Edit mode temporarily restores inline rendering irrespective of the saved window switch, so all descendants can be configured. Switching out of edit mode restores the selected global presentation. The protected General settings remains reachable in either mode. No per-Cube open-mode controls are needed. Layout JSON version 1 stores the optional boolean `openInWindow`; old layouts without it default to false. Reset restores inline mode and declared order/visibility.
