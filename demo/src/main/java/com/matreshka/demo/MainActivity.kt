package com.matreshka.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.matreshka.library.CustomActionButton
import com.matreshka.library.Cube
import com.matreshka.library.LocalCubeStyle
import com.matreshka.library.MatreshkaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { Demo() }
    }
}

@Composable
private fun Demo() {
    var mapDark by rememberSaveable { mutableStateOf(false) }
    var controlsDark by rememberSaveable { mutableStateOf(true) }
    var input by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }
    var brightness by rememberSaveable { mutableFloatStateOf(75f) }
    var scale by rememberSaveable { mutableFloatStateOf(3f) }
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val prefs = remember(context) { context.getSharedPreferences("matreshka_demo_layout", android.content.Context.MODE_PRIVATE) }
    val layout = remember(prefs) { Cube.LayoutState(prefs.getString("layout","").orEmpty()) { prefs.edit().putString("layout",it).apply() } }

    MatreshkaTheme {
        Cube(
            name = "demo",
            children = listOf(
                Cube(
                    name = "map",
                    title = "Map",
                    mat = Cube.Mat(dark = mapDark, initiallyExpanded = false, collapseToButton = true, expandControl = Cube.ExpandControl.ALWAYS),
                    data = listOf(
                        Cube.Data.Custom(name="map_theme") { ThemeSwitch(mapDark) { mapDark = it } },
                        Cube.Data.Custom(name="map_view") { DemoMap() }
                    ),
                    children = listOf(
                        Cube(name="map_layers",title="Layers",mat=Cube.Mat(collapsible=true,initiallyExpanded=false),
                            data=listOf(Cube.Data.Label(name="base_map") {"Base map"},Cube.Data.Label(name="marker") {"Location marker"})),
                        Cube(name="map_status",title="Map status",mat=Cube.Mat(collapsible=true,initiallyExpanded=false),
                            data=listOf(Cube.Data.Label(name="status") {"Map ready"}))
                    )
                ),
                Cube(
                    name = "controls",
                    title = "Controls",
                    mat = Cube.Mat(dark = controlsDark, initiallyExpanded = false, collapseToButton = true, expandControl = Cube.ExpandControl.ALWAYS),
                    data = listOf(
                        Cube.Data.Custom(name="controls_theme") { ThemeSwitch(controlsDark) { controlsDark = it } },
                        Cube.Data.Custom(name="name_input") {
                            val style = LocalCubeStyle.current
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it },
                                placeholder = { Text("Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().height(style.heightFor()),
                                shape = style.shape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = style.surfaceColor,
                                    unfocusedContainerColor = style.surfaceColor
                                )
                            )
                        },
                        Cube.Data.Custom(name="apply_name") {
                            CustomActionButton(onClick = { submitted = input.trim() }, shape = LocalCubeStyle.current.shape) { Text("Apply") }
                        },
                        Cube.Data.Custom(name="greeting") {
                            Box(Modifier.fillMaxWidth().height(LocalCubeStyle.current.heightFor()),contentAlignment=Alignment.CenterStart) {
                                Text(if(submitted.isNotEmpty()) "Hello, " + submitted else "Name not submitted",maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                        },
                        Cube.Data.Custom(name="landscape") {
                            val style = LocalCubeStyle.current
                            Image(
                                painter = painterResource(R.drawable.demo_landscape),
                                contentDescription = "Mountain landscape",
                                contentScale = ContentScale.Fit,
                                alpha = brightness / 100f,
                                modifier = Modifier.fillMaxWidth()
                                    .height(style.heightFor(scale.toInt().coerceIn(2,5)))
                                    .clip(style.shape)
                                    .background(style.surfaceColor)
                            )
                        },
                        Cube.Data.Custom(name="brightness") { SliderRow("Brightness: " + brightness.toInt() + "%", brightness, { brightness = it }, 10f..100f) },
                        Cube.Data.Custom(name="image_height") { SliderRow("Image height: " + scale.toInt() + "x", scale, { scale = kotlin.math.round(it) }, 2f..5f, steps=2) }
                    )
                ),
                Cube(
                    name="settings",title="General settings",editable=false,
                    mat=Cube.Mat(collapsible=true,initiallyExpanded=false),
                    data=listOf(Cube.Data.Custom(name="layout_editor",editable=false){
                        val style=LocalCubeStyle.current
                        Row(Modifier.fillMaxWidth().height(style.heightFor()),verticalAlignment=Alignment.CenterVertically){
                            Text("Edit interface",Modifier.weight(1f))
                            Switch(layout.editing,{layout.editing=it})
                        }
                        Row(Modifier.fillMaxWidth().height(style.heightFor()),verticalAlignment=Alignment.CenterVertically){
                            Text("Open cubes in separate windows",Modifier.weight(1f))
                            Switch(layout.openInWindow,{layout.setWindowMode(it)})
                        }
                        if(layout.editing) {
                            Text("Show or hide items; arrows reorder siblings only.")
                            CustomActionButton(onClick={layout.reset()}){Text("Reset layout")}
                        }
                    })
                )
            )
        ).Show(layout)
    }
}


@Composable
private fun ThemeSwitch(dark: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().height(LocalCubeStyle.current.heightFor()).padding(horizontal = LocalCubeStyle.current.spaceFor()), verticalAlignment = Alignment.CenterVertically) {
        Text(if (dark) "Dark theme" else "Light theme", Modifier.weight(1f))
        Switch(checked = dark, onCheckedChange = change)
    }
}

@Composable
private fun SliderRow(label: String, value: Float, onChange: (Float) -> Unit, range: ClosedFloatingPointRange<Float>, steps: Int = 0) {
    Row(Modifier.fillMaxWidth().height(LocalCubeStyle.current.heightFor()).padding(horizontal=LocalCubeStyle.current.spaceFor()), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(LocalCubeStyle.current.spaceFor())) {
        Text(label, Modifier.weight(1f))
        Slider(value, onChange, Modifier.weight(1f), valueRange=range, steps=steps)
    }
}

@Composable
private fun DemoMap() {
    val style = LocalCubeStyle.current
    val land = if (style.dark) Color(0xFF283B39) else Color(0xFFE8EBE1)
    val park = if (style.dark) Color(0xFF35554A) else Color(0xFFB7D6AB)
    val blocks = if (style.dark) Color(0xFF37464B) else Color(0xFFD5DAD5)
    val water = if (style.dark) Color(0xFF315D78) else Color(0xFF9CD4E9)
    val road = if (style.dark) Color(0xFF697981) else Color(0xFFFFFFFF)
    val mainRoad = if (style.dark) Color(0xFFB7A17B) else Color(0xFFF7D98B)
    Box(Modifier.fillMaxWidth().clip(style.shape).background(land)) {
        Canvas(Modifier.fillMaxWidth().height(style.heightFor(4)).semantics {
            contentDescription = "Illustrative city map with river, streets and a location marker"
        }) {
            val w = size.width
            val h = size.height
            fun pt(x: Float, y: Float) = Offset(w*x, h*y)
            drawRoundRect(park, pt(.03f,.08f), Size(w*.29f,h*.35f), CornerRadius(10.dp.toPx()))
            drawRoundRect(park, pt(.63f,.57f), Size(w*.33f,h*.33f), CornerRadius(10.dp.toPx()))
            for (x in listOf(.39f,.55f,.73f,.88f)) for(y in listOf(.06f,.24f,.42f)) {
                drawRoundRect(blocks, pt(x,y), Size(w*.10f,h*.12f), CornerRadius(3.dp.toPx()))
            }
            for (x in listOf(.35f,.51f,.67f,.83f)) drawLine(road, pt(x,0f),pt(x,1f),5.dp.toPx())
            for (y in listOf(.20f,.39f,.56f,.78f)) drawLine(road, pt(0f,y),pt(1f,y),5.dp.toPx())
            val river = Path().apply {
                moveTo(w*.08f,h)
                cubicTo(w*.50f,h*.74f,w*.04f,h*.53f,w*.25f,h*.30f)
                cubicTo(w*.42f,h*.12f,w*.26f,h*.03f,w*.38f,0f)
            }
            drawPath(river,water,style=androidx.compose.ui.graphics.drawscope.Stroke(width=26.dp.toPx(),cap=StrokeCap.Round))
            drawLine(mainRoad, pt(0f,.66f),pt(1f,.29f),9.dp.toPx(),cap=StrokeCap.Round)
            val center=pt(.58f,.43f)
            val pin=Color(0xFFDE5046)
            val pointer=Path().apply {
                moveTo(center.x-9.dp.toPx(),center.y+5.dp.toPx())
                lineTo(center.x+9.dp.toPx(),center.y+5.dp.toPx())
                lineTo(center.x,center.y+22.dp.toPx())
                close()
            }
            drawPath(pointer,pin)
            drawCircle(pin,12.dp.toPx(),center)
            drawCircle(Color.White,4.dp.toPx(),center)
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomEnd).padding(style.spaceFor()),
            shape = style.shape,
            color = style.surfaceColor
        ) {
            Text("Demo map", Modifier.padding(horizontal = style.spaceFor(), vertical = style.spaceFor()), style = MaterialTheme.typography.labelSmall)
        }
    }
}
