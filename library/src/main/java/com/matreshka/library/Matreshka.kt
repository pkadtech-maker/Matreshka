package com.matreshka.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class CubePopupDirection { DOWN, UP, LEFT, RIGHT }

data class CubeStyle(
 val backgroundColor: Color = Color.Unspecified,
 val contentColor: Color = Color.Unspecified,
 val cornerRadius: Dp = 10.dp,
 val shadowElevation: Dp = 6.dp,
 val textAlignment: TextAlign = TextAlign.Start,
 val popupGap: Dp = 8.dp,
 val popupDirection: CubePopupDirection = CubePopupDirection.DOWN,
 val dark: Boolean = false
) {
 val shape get() = RoundedCornerShape(cornerRadius)
 val childBackgroundColor get() = androidx.compose.ui.graphics.lerp(backgroundColor, Color.White, if(dark) 0.09f else 0.30f)
 val surfaceColor get() = childBackgroundColor
}

val LocalCubeStyle = compositionLocalOf { CubeStyle() }
private val LocalMatreshkaDark = compositionLocalOf { false }

/** Library-owned light/dark color schemes for nested Matreshka cubes. */
@Composable fun MatreshkaTheme(dark:Boolean=false, content:@Composable ()->Unit) {
 val colors=if(dark)darkColorScheme(
  primary=Color(0xFF93C5FD),onPrimary=Color(0xFF102537),
  secondary=Color(0xFFB3C8DF),onSecondary=Color(0xFF14283E),
  background=Color(0xFF10151C),onBackground=Color(0xFFE9EEF4),
  surface=Color(0xFF17202B),onSurface=Color(0xFFE9EEF4),
  surfaceVariant=Color(0xFF253340),onSurfaceVariant=Color(0xFFCED9E5),
  secondaryContainer=Color(0xFF273747),onSecondaryContainer=Color(0xFFDEEBF8)
 ) else lightColorScheme(
  primary=Color(0xFF245F9D),onPrimary=Color.White,
  background=Color(0xFFF7F8FA),onBackground=Color(0xFF17212D),
  surface=Color(0xFFF7F8FA),onSurface=Color(0xFF17212D),
  surfaceVariant=Color(0xFFE2E8F0),onSurfaceVariant=Color(0xFF334155),
  secondaryContainer=Color(0xFFDCEBF7),onSecondaryContainer=Color(0xFF172F44)
 )
 MaterialTheme(colorScheme=colors) {
  CompositionLocalProvider(LocalMatreshkaDark provides dark) {
   Surface(color=colors.background,modifier=Modifier.fillMaxSize()) { content() }
  }
 }
}

private val CubeCornerShape = RoundedCornerShape(10.dp)

data class Cube(
 val name: String,
 val mat: Mat? = null,
 val title: String? = null,
 val button: Action? = null,
 val data: List<Data> = emptyList(),
 val children: List<Cube> = emptyList(),
 val order: List<Part> = Part.entries.toList(),
 val format: Format = Format()
) {
 enum class Part { TITLE, BUTTON, DATA, CHILDREN }
 data class Format(val font: FontFamily = FontFamily.Default, val align: TextAlign = TextAlign.Start, val minSp: Int = 10, val maxSp: Int = 20)
 enum class ExpandControl { AUTO, ALWAYS, NEVER }
 data class Mat(val fullscreen: Boolean = false, val width: Float = 1f, val height: Float? = null, val position: Alignment = Alignment.TopCenter, val color: Color = Color.Unspecified, val transparency: Int = 0, val collapsible: Boolean = false, val initiallyExpanded: Boolean = true, val expandControl: ExpandControl = ExpandControl.AUTO, val collapseControl: ExpandControl = ExpandControl.AUTO)
 data class Action(val text: String, val target: String? = null, val background: (suspend () -> Unit)? = null, val fullscreen: Boolean? = null) {
  init { require((target != null) xor (background != null)) }
 }
 sealed interface Data {
  data class Label(val value: () -> String): Data
  data class Input(val label: String, val initial: String = "", val onChange: (String)->Unit = {}): Data
  data class Confirm(val label: String, val onConfirm: (Boolean,String)->Unit): Data
  data class Custom(val content: @Composable ()->Unit): Data
 }
 @Composable fun Show() {
  val registry = linkedMapOf<String,Cube>()
  fun register(c: Cube) { require(registry.put(c.name,c)==null) { "Duplicate cube: "+c.name }; c.children.forEach(::register) }
  register(this)
  var stack by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
  val states=remember { mutableStateMapOf<String,Boolean>() }
  val holder=rememberSaveableStateHolder()
  val scope=rememberCoroutineScope()
  val current=stack.lastOrNull()?.substringBeforeLast("|")?.let { registry[it] } ?: this
  val override=stack.lastOrNull()?.substringAfterLast("|")?.let { if(it=="null") null else it.toBoolean() }
  val back: ()->Unit = { if(stack.isNotEmpty()) stack=ArrayList(stack.dropLast(1)) }
  BackHandler(stack.isNotEmpty(),back)
  val open: (Action)->Unit = { a ->
   if(a.target!=null) { require(registry.containsKey(a.target)); stack=ArrayList(stack+ (a.target+"|"+a.fullscreen)) }
   else scope.launch { withContext(Dispatchers.IO) { a.background?.invoke() } }
  }
  BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
   val viewportPx=with(LocalDensity.current){maxHeight.roundToPx()}
   holder.SaveableStateProvider(current.name) {
    Column(Modifier.fillMaxSize()) {
     if(stack.isNotEmpty() && current.mat==null) TextButton(onClick=back){ Text("Back") }
     Box(Modifier.weight(1f).fillMaxWidth()) { Render(current,open,override,true,back=if(stack.isNotEmpty()) back else null,viewportPx=viewportPx,states=states) }
    }
   }
  }
 }
}

@Composable private fun Fit(value:String, f:Cube.Format, modifier:Modifier=Modifier, color:Color=LocalContentColor.current) {
 val style=TextStyle(fontFamily=f.font,textAlign=f.align,color=color)
 // Measure a single line first; allow wrapping only at minimum size.
 BoxWithConstraints(modifier.fillMaxWidth()) {
  val measurer=androidx.compose.ui.text.rememberTextMeasurer()
  val density=androidx.compose.ui.platform.LocalDensity.current
  val width=with(density){maxWidth.roundToPx()}
  val size=(f.maxSp downTo f.minSp).firstOrNull { measurer.measure(value,style.copy(fontSize=it.sp),softWrap=false,maxLines=1).size.width<=width } ?: f.minSp
  BasicText(value,style=style.copy(fontSize=size.sp),softWrap=size==f.minSp)
 }
}
@Composable private fun Render(c:Cube, open:(Cube.Action)->Unit, override:Boolean?=null, top:Boolean=false, back:(()->Unit)?=null, viewportPx:Int=0, states:MutableMap<String,Boolean>) {
 val m=c.mat
 val inherited=LocalCubeStyle.current
 val style=inherited.copy(
  backgroundColor=m?.color?.takeUnless { it==Color.Unspecified } ?: if(m!=null && inherited.backgroundColor!=Color.Unspecified) inherited.childBackgroundColor else inherited.backgroundColor.takeUnless { it==Color.Unspecified } ?: MaterialTheme.colorScheme.surface,
  contentColor=inherited.contentColor.takeUnless { it==Color.Unspecified } ?: MaterialTheme.colorScheme.onSurface,
  dark=LocalMatreshkaDark.current,
  textAlignment=c.format.align
 )
 val forced=top && back!=null && (override ?: m?.fullscreen ?: false)
 val expanded=forced || (states[c.name] ?: m?.initiallyExpanded ?: true)
 val setExpanded:(Boolean)->Unit={ if(!forced) states[c.name]=it }
 val collapsibleChildren=c.children.filter { it.mat?.collapsible==true }
 val anyChildExpanded=collapsibleChildren.any { states[it.name] ?: it.mat?.initiallyExpanded ?: true }
 val showGroup=expanded && when(m?.collapseControl) {
  Cube.ExpandControl.ALWAYS -> collapsibleChildren.isNotEmpty()
  Cube.ExpandControl.AUTO -> collapsibleChildren.size>=2
  else -> false
 }
 var expandedHeight by rememberSaveable(c.name){mutableStateOf(0)}
 val showExpand = !top && when(m?.expandControl) {
  Cube.ExpandControl.ALWAYS -> true
  Cube.ExpandControl.AUTO -> viewportPx>0 && expandedHeight>viewportPx*0.75f
  else -> false
 }
 val full=override ?: m?.fullscreen ?: false
 val shape=CubeCornerShape
 Box(Modifier.fillMaxWidth().then(if(top) Modifier.fillMaxHeight() else Modifier),contentAlignment=m?.position ?: Alignment.TopCenter) {
  val base=if(m==null) Modifier.fillMaxWidth() else Modifier.fillMaxWidth(if(full) 1f else m.width.coerceIn(.1f,1f))
   .then(if(full && top) Modifier.fillMaxHeight() else if(top && m.height!=null) Modifier.fillMaxHeight(m.height.coerceIn(.1f,1f)) else Modifier)
   .clip(shape).background(style.backgroundColor.copy(alpha=1f-m.transparency.coerceIn(0,100)/100f)).padding(8.dp)
  Column(base.onSizeChanged { if(expanded) expandedHeight=it.height }.animateContentSize().then(if(top) Modifier.verticalScroll(rememberScrollState()) else Modifier),verticalArrangement=Arrangement.spacedBy(6.dp)) {
   val header: @Composable ()->Unit = {
    if(c.title!=null || m?.collapsible==true) {
     val gesture=if(m?.collapsible==true && !forced) Modifier.clickable { setExpanded(!expanded) }.pointerInput(Unit){
      var dy=0f
      detectVerticalDragGestures(onDragStart={dy=0f},onVerticalDrag={change,amount->change.consume();dy+=amount},onDragEnd={if(dy>30.dp.toPx()) setExpanded(true) else if(dy< -30.dp.toPx()) setExpanded(false)})
     } else Modifier
     Fit(c.title ?: c.name,c.format,gesture.padding(8.dp),color=style.contentColor)
    }
   }
   if(m!=null) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
    Box(Modifier.weight(1f)) { if(Cube.Part.TITLE in c.order) header() }
    if((m.collapsible && !forced) || showGroup || showExpand || back!=null) {
     var menuOpen by remember { mutableStateOf(false) }
     Box {
      IconButton(onClick={menuOpen=true},modifier=Modifier.size(48.dp)) {
       Canvas(Modifier.size(20.dp).semantics { contentDescription="Mat controls" }) {
        for(y in listOf(.2f,.5f,.8f)) drawCircle(style.contentColor,1.7.dp.toPx(),androidx.compose.ui.geometry.Offset(size.width/2,size.height*y))
       }
      }
      if(menuOpen) Popup(
       popupPositionProvider=remember { MatLeftMenuPositionProvider() },
       onDismissRequest={menuOpen=false},
       properties=PopupProperties(focusable=true)
      ) {
       Surface(shape=style.shape,color=style.surfaceColor.copy(alpha=1f),tonalElevation=0.dp,shadowElevation=style.shadowElevation) {
       Row(Modifier.padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically) {
    if(m.collapsible && !forced) IconButton(onClick={menuOpen=false;setExpanded(!expanded)},modifier=Modifier.size(48.dp)) {
     MatChevron(expanded,false,if(expanded) "Collapse cube" else "Expand contents")
    }
    if(showGroup) IconButton(onClick={menuOpen=false;collapsibleChildren.forEach { states[it.name]=!anyChildExpanded }},modifier=Modifier.size(48.dp)) {
     MatChevron(anyChildExpanded,true,if(anyChildExpanded) "Collapse children" else "Expand children")
    }
    if(showExpand || back!=null) IconButton(onClick={ menuOpen=false; if(top) back?.invoke() else open(Cube.Action("Full screen",c.name,fullscreen=true)) },modifier=Modifier.size(48.dp)) {
     androidx.compose.foundation.Canvas(Modifier.size(20.dp).semantics { contentDescription=if(top) "Restore cube" else "Expand cube" }) {
      val w=size.width; val h=size.height; val a=w*.32f; val b=w*.12f; val ink=style.contentColor
      for(x in listOf(1f,-1f)) for(y in listOf(1f,-1f)) {
       val cx=w/2+x*(if(top) b else w/2-b); val cy=h/2+y*(if(top) b else h/2-b)
       val sign=if(top) 1f else -1f
       drawLine(ink,androidx.compose.ui.geometry.Offset(cx,cy),androidx.compose.ui.geometry.Offset(cx+sign*x*a,cy),2.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round)
       drawLine(ink,androidx.compose.ui.geometry.Offset(cx,cy),androidx.compose.ui.geometry.Offset(cx,cy+sign*y*a),2.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round)
      }
     }
    }

       }
       }
      }
     }
    }
   }
   for(part in c.order.distinct()) {
    if(part==Cube.Part.TITLE) { if(m==null) header() }
    else if(expanded) when(part) {
     Cube.Part.BUTTON -> c.button?.let { a -> Button(onClick={open(a)},modifier=Modifier.fillMaxWidth(),shape=CubeCornerShape){Fit(a.text,c.format)} }
     Cube.Part.DATA -> c.data.forEachIndexed { i,d -> key(i){ CompositionLocalProvider(LocalCubeStyle provides style) { RenderData(d,c.format) } } }
     Cube.Part.CHILDREN -> c.children.forEach { child -> key(child.name){CompositionLocalProvider(LocalCubeStyle provides style) { Render(child,open,viewportPx=viewportPx,states=states) }} }
     else -> Unit
    }
   }
  }
 }
}
@Composable private fun RenderData(d:Cube.Data,f:Cube.Format) {
 when(d) {
  is Cube.Data.Label -> Fit(d.value(),f)
  is Cube.Data.Input -> {
   var value by rememberSaveable {mutableStateOf(d.initial)}
   Fit(d.label,f)
   Surface(shape=LocalCubeStyle.current.shape,color=LocalCubeStyle.current.surfaceColor) {
    BasicTextField(value,{value=it;d.onChange(it)},Modifier.fillMaxWidth().padding(12.dp),textStyle=TextStyle(fontFamily=f.font,textAlign=f.align,fontSize=f.maxSp.sp,color=MaterialTheme.colorScheme.onSurface))
   }
  }
  is Cube.Data.Confirm -> {
   var checked by rememberSaveable {mutableStateOf(false)}
   var value by rememberSaveable {mutableStateOf("")}
   Fit(d.label,f)
   Row(verticalAlignment=Alignment.CenterVertically){
    Checkbox(checked,{checked=it})
    OutlinedTextField(value,{value=it},Modifier.weight(1f),singleLine=true,shape=LocalCubeStyle.current.shape,colors=OutlinedTextFieldDefaults.colors(focusedContainerColor=LocalCubeStyle.current.surfaceColor,unfocusedContainerColor=LocalCubeStyle.current.surfaceColor))
    Button(onClick={d.onConfirm(checked,value)},shape=CubeCornerShape){Text("OK")}
   }
  }
  is Cube.Data.Custom -> d.content()
 }
}


@Composable private fun MatChevron(up:Boolean,double:Boolean,description:String) {
 val ink=MaterialTheme.colorScheme.onSurface
 Canvas(Modifier.size(20.dp).semantics { contentDescription=description }) {

  val dy=size.height*.20f*(if(up) 1f else -1f)
  for(center in if(double) listOf(.33f,.67f) else listOf(.5f)) {
   val y=size.height*center-dy/2
   val a=androidx.compose.ui.geometry.Offset(size.width*.23f,y+dy)
   val b=androidx.compose.ui.geometry.Offset(size.width*.5f,y)
   val c=androidx.compose.ui.geometry.Offset(size.width*.77f,y+dy)
   drawLine(ink,a,b,2.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round)
   drawLine(ink,b,c,2.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round)
  }
 }
}
private class MatLeftMenuPositionProvider : PopupPositionProvider {
 override fun calculatePosition(anchorBounds:IntRect,windowSize:IntSize,layoutDirection:LayoutDirection,popupContentSize:IntSize):IntOffset {
  val gap=(anchorBounds.width/6).coerceAtLeast(1)
  val x=(anchorBounds.left-popupContentSize.width-gap).coerceIn(0,(windowSize.width-popupContentSize.width).coerceAtLeast(0))
  val y=(anchorBounds.top+(anchorBounds.height-popupContentSize.height)/2).coerceIn(0,(windowSize.height-popupContentSize.height).coerceAtLeast(0))
  return IntOffset(x,y)
 }
}