package com.matreshka.demo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import com.matreshka.library.Cube
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

class MainActivity: ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  enableEdgeToEdge()
  setContent {
   var count by rememberSaveable {mutableIntStateOf(0)}
   var status by rememberSaveable {mutableStateOf("Ready")}
   var full by rememberSaveable {mutableStateOf(false)}
   var opacity by rememberSaveable {mutableFloatStateOf(25f)}
   var width by rememberSaveable {mutableFloatStateOf(.85f)}
   var bottom by rememberSaveable {mutableStateOf(false)}
   var reverse by rememberSaveable {mutableStateOf(false)}
   MaterialTheme {
    Cube(name="main",title="Matreshka 0.1.0",mat=Cube.Mat(fullscreen=true,color=Color.LightGray,collapsible=true),
     button=Cube.Action("Open inner cube","inner",fullscreen=full),
     data=listOf(Cube.Data.Label{"Static text / operations: "+count+" / "+status},
      Cube.Data.Input("Retained input"),
      Cube.Data.Confirm("Checkbox + input + confirmation"){checked,value->status="$"+"checked: "+checked+" / "+value},
      Cube.Data.Custom {
       Text("Fullscreen on call"); Switch(full,{full=it})
       Text("Transparency: "+opacity.toInt()+"%"); Slider(opacity,{opacity=it},valueRange=0f..100f)
       Text("Window width: "+(width*100).toInt()+"%"); Slider(width,{width=it},valueRange=.3f..1f)
       Text("Bottom position"); Switch(bottom,{bottom=it})
       Text("Reverse order"); Switch(reverse,{reverse=it})
      }),
     children=listOf(Cube(name="inner",title="Inner cube",mat=Cube.Mat(width=width,position=if(bottom) Alignment.BottomCenter else Alignment.TopCenter,color=Color(0xFF90CAF9),transparency=opacity.toInt(),collapsible=true),
      format=Cube.Format(font=FontFamily.Monospace,align=TextAlign.Start),
      button=Cube.Action("Run background operation",background={delay(400);withContext(Dispatchers.Main){count++;status="Done"}}),
      data=listOf(Cube.Data.Label{"Dynamic counter: "+count},Cube.Data.Input("Inner retained input"),Cube.Data.Label{"Long text automatically shrinks before wrapping when it reaches minimum font size."}),
      order=if(reverse) listOf(Cube.Part.TITLE,Cube.Part.DATA,Cube.Part.BUTTON,Cube.Part.CHILDREN) else Cube.Part.entries.toList(),
      children=listOf(Cube(name="button_only",button=Cube.Action("Button without mat",background={withContext(Dispatchers.Main){count++}})))
     ))
    ).Show()
   }
  }
 }
}

