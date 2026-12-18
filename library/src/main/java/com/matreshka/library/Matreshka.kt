package com.matreshka.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class CubePopupDirection { DOWN, UP, LEFT, RIGHT }

private val DefaultRowHeight = 56.dp

data class CubeStyle(
 val backgroundColor: Color = Color.Unspecified,
 val contentColor: Color = Color.Unspecified,
 val cornerRadius: Dp = 10.dp,
 val shadowElevation: Dp = 6.dp,
 val textAlignment: TextAlign = TextAlign.Start,
 val popupGap: Dp = 7.dp,
 val popupDirection: CubePopupDirection = CubePopupDirection.DOWN,
 val dark: Boolean = false, val rowHeight: Dp = DefaultRowHeight
) {
 fun heightFor(units: Int = 1): Dp { require(units >= 1); return rowHeight * units }
 /** Local Custom actions are visually subordinate to a full-height Cube Action. */
 val customActionHeight: Dp get() = rowHeight * 0.7f
 /** Shared spacing module S = H/8; every visible gap and padding is N*S. */
 val spacingUnit: Dp get() = rowHeight / 8f
 fun spaceFor(units: Int = 1): Dp { require(units >= 0); return spacingUnit * units }
 val shape get() = RoundedCornerShape(cornerRadius)
 val childBackgroundColor get() = androidx.compose.ui.graphics.lerp(backgroundColor, Color.White, if(dark) 0.09f else 0.30f)
 val surfaceColor get() = childBackgroundColor
}

val LocalCubeStyle = compositionLocalOf { CubeStyle() }
private val LocalMatreshkaDark = compositionLocalOf { false }

/** Optional style helper for application-owned Cube.Data.Custom actions.
 * The visible button is 0.7H; keep a minimum 48dp allocation for touch accessibility.
 */
@Composable fun CustomActionButton(
 onClick:()->Unit, enabled:Boolean=true, modifier:Modifier=Modifier,
 compact:Boolean=false, shape:androidx.compose.ui.graphics.Shape=ButtonDefaults.shape,
 content:@Composable RowScope.()->Unit
){
 val style=LocalCubeStyle.current
 Box(modifier.then(if(compact)Modifier else Modifier.fillMaxWidth()).heightIn(min=maxOf(style.customActionHeight,48.dp)),contentAlignment=Alignment.Center){
  Button(onClick=onClick,enabled=enabled,
   modifier=Modifier.then(if(compact)Modifier else Modifier.fillMaxWidth()).height(style.customActionHeight),
   shape=shape,contentPadding=PaddingValues(horizontal=style.spaceFor(2),vertical=0.dp),
   content=content)
 }
}

/** Library-owned light/dark color schemes for nested Matreshka cubes. */
@Composable fun MatreshkaTheme(dark:Boolean=false, content:@Composable ()->Unit) {
 CubeThemeScope(dark) {
  Surface(color=MaterialTheme.colorScheme.background,modifier=Modifier.fillMaxSize()) { content() }
 }
}

@Composable private fun CubeThemeScope(dark:Boolean, content:@Composable ()->Unit) {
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
   CompositionLocalProvider(LocalCubeStyle provides CubeStyle(dark=dark,rowHeight=DefaultRowHeight * (LocalDensity.current.fontScale / 1.3f).coerceAtLeast(1f),popupGap=7.dp * (LocalDensity.current.fontScale / 1.3f).coerceAtLeast(1f)), LocalContentColor provides colors.onSurface) { content() }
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
 val format: Format = Format(),
 val visible: Boolean = true,
 val editable: Boolean = true
) {
 enum class Part { TITLE, BUTTON, DATA, CHILDREN }
 data class Format(val font: FontFamily = FontFamily.Default, val align: TextAlign = TextAlign.Start, val minSp: Int = 10, val maxSp: Int = 20)
 enum class ExpandControl { AUTO, ALWAYS, NEVER }
 data class Mat(val fullscreen: Boolean = false, val width: Float = 1f, val height: Float? = null, val position: Alignment = Alignment.TopCenter, val color: Color = Color.Unspecified, val transparency: Int = 0, val collapsible: Boolean = false, val initiallyExpanded: Boolean = true, val expandControl: ExpandControl = ExpandControl.AUTO, val collapseControl: ExpandControl = ExpandControl.AUTO, val dark: Boolean? = null, val collapseToButton: Boolean = false)
 data class Action(val text: String, val target: String? = null, val background: (suspend () -> Unit)? = null, val fullscreen: Boolean? = null) {
  init { require((target != null) xor (background != null)) }
 }
 sealed interface Data {
  val name: String?
  val visible: Boolean
  val editable: Boolean
  data class Label(override val name:String?=null, override val visible:Boolean=true, override val editable:Boolean=true, val value: () -> String): Data
  data class Input(val label: String, val initial: String = "", override val name:String?=null, override val visible:Boolean=true, override val editable:Boolean=true, val onChange: (String)->Unit = {}): Data
  data class Confirm(val label: String, override val name:String?=null, override val visible:Boolean=true, override val editable:Boolean=true, val onConfirm: (Boolean,String)->Unit): Data
  data class Custom(override val name:String?=null, override val visible:Boolean=true, override val editable:Boolean=true, val content: @Composable ()->Unit): Data
 }
 /** Presentation state only. The app owns editing mode and storage; business state remains independent. */
 @Stable class LayoutState(initial:String="", private val onChanged:(String)->Unit={}){
  var editing by mutableStateOf(false)
  private val visibility=mutableStateMapOf<String,Boolean>()
  private val orders=mutableStateMapOf<String,List<String>>()
  private data class SavedLayout(val visibility:Map<String,Boolean>,val orders:Map<String,List<String>>)
  companion object {
   private fun decode(serialized:String):SavedLayout {
    val json=JSONObject(serialized)
    require(json.getInt("version")==1) { "Unsupported Matreshka layout version" }
    val v=json.getJSONObject("visibility")
    val o=json.getJSONObject("orders")
    val restoredVisibility=v.keys().asSequence().associateWith{key->
     v.get(key) as? Boolean ?: error("Invalid layout visibility")
    }
    val restoredOrders=o.keys().asSequence().associateWith{group->
     val list=o.getJSONArray(group)
     (0 until list.length()).map{index->
      list.get(index) as? String ?: error("Invalid layout order")
     }.distinct()
    }
    return SavedLayout(restoredVisibility,restoredOrders)
   }
   /** Strict validation for portable backups, without modifying existing layout. */
   fun validate(serialized:String){decode(serialized)}
  }
  init {
   if(initial.isNotBlank())runCatching{
    val restored=decode(initial)
    visibility.putAll(restored.visibility);orders.putAll(restored.orders)
   }
  }
  /** Restores presentation state only; invalid input leaves the current layout untouched. */
  fun restore(serialized:String){
   val restored=decode(serialized)
   visibility.clear();visibility.putAll(restored.visibility)
   orders.clear();orders.putAll(restored.orders)
   editing=false
   changed()
  }
  internal fun isVisible(id:String,default:Boolean,editable:Boolean)=if(editable)visibility[id] ?: default else default
  internal fun setVisible(id:String,value:Boolean){visibility[id]=value;changed()}
  internal fun ordered(group:String,ids:List<String>):List<String>{
   val previous=orders[group].orEmpty().filter{it in ids}.distinct()
   return previous+ids.filter{it !in previous}
  }
  internal fun move(group:String,ids:List<String>,id:String,target:String):Boolean{
   val order=ordered(group,ids).toMutableList()
   val from=order.indexOf(id);val to=order.indexOf(target)
   if(from<0 || to<0 || from==to)return false
   order.removeAt(from);order.add(to,id)
   orders[group]=order;changed();return true
  }
  fun serialize():String=JSONObject().apply{
   put("version",1)
   put("visibility",JSONObject().apply{visibility.forEach{(id,value)->put(id,value)}})
   put("orders",JSONObject().apply{orders.forEach{(group,ids)->put(group,JSONArray(ids))}})
  }.toString()
  fun reset(){visibility.clear();orders.clear();changed()}
  private fun changed(){onChanged(serialize())}
 }
 @Composable fun Show(layout:LayoutState?=null) {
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
     if(stack.isNotEmpty() && current.mat==null) TextButton(onClick=back,modifier=Modifier.height(LocalCubeStyle.current.heightFor())){ Text("Back") }
     Box(Modifier.weight(1f).fillMaxWidth()) { Render(current,open,override,true,back=if(stack.isNotEmpty()) back else null,viewportPx=viewportPx,states=states,layout=layout) }
    }
   }
  }
 }
}

/** Round content up to the next row without clipping multiline text. */
private fun Modifier.heightOnGrid(unit: Dp): Modifier = layout { measurable, constraints ->
 val row = unit.roundToPx().coerceAtLeast(1)
 val child = measurable.measure(constraints)
 val height = (((maxOf(child.height, row) + row - 1) / row) * row).coerceIn(constraints.minHeight,constraints.maxHeight)
 layout(child.width,height) { child.placeRelative(0,((height-child.height)/2).coerceAtLeast(0)) }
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
@Composable private fun Render(c:Cube, open:(Cube.Action)->Unit, override:Boolean?=null, top:Boolean=false, back:(()->Unit)?=null, viewportPx:Int=0, states:MutableMap<String,Boolean>, layout:Cube.LayoutState?=null, editTools:(@Composable (CubeStyle,Color)->Unit)?=null, shown:Boolean=true) {
 val content: @Composable ()->Unit = { RenderBody(c,open,override,top,back,viewportPx,states,layout,editTools,shown) }
 val dark=c.mat?.dark
 if(dark!=null) CubeThemeScope(dark,content) else content()
}

@Composable private fun RenderBody(c:Cube, open:(Cube.Action)->Unit, override:Boolean?=null, top:Boolean=false, back:(()->Unit)?=null, viewportPx:Int=0, states:MutableMap<String,Boolean>, layout:Cube.LayoutState?, editTools:(@Composable (CubeStyle,Color)->Unit)?, shown:Boolean) {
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
 val editing=layout?.editing==true
 val collapsibleChildren=c.children.filter { (editing || (layout?.isVisible(cubeId(it),it.visible,it.editable) ?: it.visible)) && it.mat?.let { mat -> mat.collapsible || mat.collapseToButton } == true }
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
   .clip(shape).background(style.backgroundColor.copy(alpha=1f-m.transparency.coerceIn(0,100)/100f)).padding(style.spaceFor())
  Column(base.onSizeChanged { if(expanded) expandedHeight=it.height }.animateContentSize().then(if(top) Modifier.verticalScroll(rememberScrollState()) else Modifier),verticalArrangement=Arrangement.spacedBy(style.spaceFor())) {
   val header: @Composable ()->Unit = {
    if(c.title!=null || m?.collapsible==true || m?.collapseToButton==true) {
     // Root verticalScroll must win vertical drags, even if they begin on a Mat title.
     // Use Compose clickable for a deliberate tap (its built-in touch slop cancels
     // a click when the parent scroll takes over). Never consume drag events here.
     val gesture=if(m?.collapsible==true && !forced) Modifier.clickable { setExpanded(!expanded) } else Modifier
     Fit(c.title ?: c.name,c.format,gesture.heightOnGrid(style.rowHeight).padding(horizontal=style.spaceFor()),color=style.contentColor)
    }
   }
   // Floating popup visuals use 6S = 42dp, while primary controls remain 1H = 56dp.
   val popupToolSize=style.spaceFor(6)
   val popupGapPx=with(LocalDensity.current) { style.popupGap.roundToPx() }
   // The primary button and its Mat tools are one header surface, not two sibling widgets.
   // Only the title area toggles expansion; the trailing overflow icon has its own click target.
   val primaryHeader=m?.collapseToButton==true && !forced
   if(m!=null) Row(
    Modifier.fillMaxWidth().then(if(primaryHeader) Modifier.clip(style.shape).background(MaterialTheme.colorScheme.primary) else Modifier),
    verticalAlignment=Alignment.CenterVertically
   ) {
    if(editTools!=null) editTools(style,if(primaryHeader)MaterialTheme.colorScheme.onPrimary else style.contentColor)
    if(primaryHeader) {
     Box(
      Modifier.weight(1f).height(style.heightFor()).clickable { setExpanded(!expanded) }
       .padding(horizontal=style.spaceFor(2)),
      contentAlignment=Alignment.CenterStart
     ) {
      Fit(c.title ?: c.name,c.format,color=MaterialTheme.colorScheme.onPrimary.copy(alpha=if(shown)1f else .45f))
     }
    } else Box(Modifier.weight(1f).alpha(if(shown)1f else .45f)) { if(Cube.Part.TITLE in c.order) header() }
    val headerInk=if(primaryHeader) MaterialTheme.colorScheme.onPrimary else style.contentColor
    if(((m.collapsible || m.collapseToButton) && !forced) || showGroup || showExpand || back!=null) {
     var menuOpen by remember { mutableStateOf(false) }
     Box {
      IconButton(onClick={menuOpen=true},modifier=Modifier.size(style.heightFor())) {
       Canvas(Modifier.size(20.dp).semantics { contentDescription="Mat controls" }) {
        for(y in listOf(.2f,.5f,.8f)) drawCircle(headerInk,1.7.dp.toPx(),androidx.compose.ui.geometry.Offset(size.width/2,size.height*y))
       }
      }
      if(menuOpen) Popup(
       popupPositionProvider=remember(popupGapPx) { MatLeftMenuPositionProvider(popupGapPx) },
       onDismissRequest={menuOpen=false},
       properties=PopupProperties(focusable=true)
      ) {
       Surface(shape=style.shape,color=style.surfaceColor.copy(alpha=1f),tonalElevation=0.dp,shadowElevation=style.shadowElevation) {
       Row(Modifier.padding(horizontal=style.spaceFor()),verticalAlignment=Alignment.CenterVertically) {
    if((m.collapsible || m.collapseToButton) && !forced) IconButton(onClick={menuOpen=false;setExpanded(!expanded)},modifier=Modifier.size(popupToolSize)) {
     MatChevron(expanded,false,if(expanded) "Collapse cube" else "Expand contents")
    }
    if(showGroup) IconButton(onClick={menuOpen=false;collapsibleChildren.forEach { states[it.name]=!anyChildExpanded }},modifier=Modifier.size(popupToolSize)) {
     MatChevron(anyChildExpanded,true,if(anyChildExpanded) "Collapse children" else "Expand children")
    }
    if(showExpand || back!=null) IconButton(onClick={ menuOpen=false; if(top) back?.invoke() else open(Cube.Action("Full screen",c.name,fullscreen=true)) },modifier=Modifier.size(popupToolSize)) {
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
   if(m==null && editTools!=null){
    Row(Modifier.fillMaxWidth().heightIn(min=style.heightFor()),verticalAlignment=Alignment.CenterVertically){
     editTools(style,style.contentColor);Box(Modifier.weight(1f).alpha(if(shown)1f else .45f)){Fit(c.title ?: c.name,c.format)}
    }
   }
   for(part in c.order.distinct()) {
    if(part==Cube.Part.TITLE) { if(m==null && editTools==null) header() }
    else if(expanded) when(part) {
     Cube.Part.BUTTON -> c.button?.let { a -> Button(onClick={open(a)},modifier=Modifier.fillMaxWidth().height(style.heightFor()),shape=CubeCornerShape){Fit(a.text,c.format)} }
     Cube.Part.DATA -> CompositionLocalProvider(LocalCubeStyle provides style) { RenderDataGroup(c,layout) }
     Cube.Part.CHILDREN -> CompositionLocalProvider(LocalCubeStyle provides style) { RenderChildGroup(c,layout,open,viewportPx,states) }
     else -> Unit
    }
   }
  }
 }
}
/** Stable identities: cubes are global; data is scoped to the owning Mat. */
private fun cubeId(c:Cube)="cube:"+c.name
private fun dataId(c:Cube,d:Cube.Data,index:Int)="data:"+c.name.length+":"+c.name+":"+(d.name?.let{"name:"+it} ?: "index:"+index)
private fun groupId(c:Cube,part:Cube.Part)=c.name.length.toString()+":"+c.name+":"+part.name

/** A drag is local to this specific sibling group; there is no cross-group drop target. */
private class SiblingDrag {
 private data class Bounds(val top:Float,val height:Float)
 private val bounds=mutableMapOf<String,Bounds>()
 private var pointerY=0f
 private var dragging:String?=null
 fun record(id:String,top:Float,height:Float){bounds[id]=Bounds(top,height)}
 fun start(id:String,y:Float){dragging=id;pointerY=y}
 fun end(){dragging=null}
 fun drag(id:String,dy:Float,ids:List<String>,threshold:Float,move:(String)->Boolean){
  if(dragging!=id)return
  pointerY+=dy
  val index=ids.indexOf(id)
  if(index<0 || dy==0f)return
  val candidate=ids.getOrNull(index+if(dy>0f)1 else -1) ?: return
  val b=bounds[candidate] ?: return
  val line=b.top+minOf(b.height/2f,threshold)
  if((dy>0 && pointerY>line)||(dy<0 && pointerY<line))move(candidate)
 }
}

@Composable private fun EditTools(
 id:String, label:String, visible:Boolean, style:CubeStyle, group:SiblingDrag, ids:List<String>,
 onVisible:(Boolean)->Unit,onMove:(String)->Boolean,ink:Color=style.contentColor
){
 val latestIds by rememberUpdatedState(ids)
 val latestMove by rememberUpdatedState(onMove)
 var handleTop by remember { mutableFloatStateOf(0f) }
 val threshold=with(LocalDensity.current){style.heightFor().toPx()/2f}
 val index=ids.indexOf(id)
 val actions=buildList {
  if(index>0)add(CustomAccessibilityAction("Move up"){latestIds.getOrNull(latestIds.indexOf(id)-1)?.let{latestMove(it)} ?: false})
  if(index>=0 && index<ids.lastIndex)add(CustomAccessibilityAction("Move down"){latestIds.getOrNull(latestIds.indexOf(id)+1)?.let{latestMove(it)} ?: false})
 }
 Row(Modifier.height(style.heightFor()),verticalAlignment=Alignment.CenterVertically){
  Box(Modifier.size(style.heightFor()),contentAlignment=Alignment.Center){
   Switch(checked=visible,onCheckedChange=onVisible,modifier=Modifier.semantics{contentDescription="Show "+label})
  }
  Box(Modifier.size(style.heightFor()).onGloballyPositioned{handleTop=it.positionInRoot().y}
    .semantics{contentDescription="Reorder "+label;customActions=actions}
    .pointerInput(id,group,threshold){
     detectDragGestures(onDragStart={group.start(id,handleTop+it.y)},onDragEnd={group.end()},onDragCancel={group.end()}){change,amount->
      change.consume();group.drag(id,amount.y,latestIds,threshold,latestMove)
     }
    },contentAlignment=Alignment.Center){
   Canvas(Modifier.size(20.dp)){
    for(y in listOf(.25f,.5f,.75f))drawLine(ink,Offset(size.width*.16f,size.height*y),Offset(size.width*.84f,size.height*y),2.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round)
   }
  }
 }
}

@Composable private fun RenderDataGroup(c:Cube,layout:Cube.LayoutState?){
 val groupKey=groupId(c,Cube.Part.DATA)
 val entries=c.data.mapIndexed{i,d->dataId(c,d,i) to d}
 require(entries.map{it.first}.distinct().size==entries.size){"Duplicate data name on "+c.name}
 val byId=entries.toMap()
 val ids=layout?.ordered(groupKey,entries.map{it.first}) ?: entries.map{it.first}
 val editing=layout?.editing==true
 val tracker=remember(groupKey){SiblingDrag()}
 val holder=rememberSaveableStateHolder()
 val style=LocalCubeStyle.current
 ids.forEach{id->
  val d=byId.getValue(id)
  val visible=layout?.isVisible(id,d.visible,d.editable) ?: d.visible
  if(visible || editing && d.editable)key(id){
   holder.SaveableStateProvider(id){
    if(editing && d.editable){
     Row(Modifier.fillMaxWidth().onGloballyPositioned{tracker.record(id,it.positionInRoot().y,it.size.height.toFloat())},verticalAlignment=Alignment.Top){
      EditTools(id,d.name ?: "data item",visible,style,tracker,ids,{layout.setVisible(id,it)},{target->layout.move(groupKey,ids,id,target)})
      Column(Modifier.weight(1f).alpha(if(visible)1f else .45f),verticalArrangement=Arrangement.spacedBy(style.spaceFor())){RenderData(d,c.format)}
     }
    }else if(editing)Column(Modifier.fillMaxWidth().onGloballyPositioned{tracker.record(id,it.positionInRoot().y,it.size.height.toFloat())},verticalArrangement=Arrangement.spacedBy(style.spaceFor())){RenderData(d,c.format)} else RenderData(d,c.format)
   }
  }
 }
}

@Composable private fun RenderChildGroup(c:Cube,layout:Cube.LayoutState?,open:(Cube.Action)->Unit,viewportPx:Int,states:MutableMap<String,Boolean>){
 val groupKey=groupId(c,Cube.Part.CHILDREN)
 val entries=c.children.associateBy(::cubeId)
 val ids=layout?.ordered(groupKey,entries.keys.toList()) ?: entries.keys.toList()
 val editing=layout?.editing==true
 val tracker=remember(groupKey){SiblingDrag()}
 val holder=rememberSaveableStateHolder()
 val style=LocalCubeStyle.current
 ids.forEach{id->
  val child=entries.getValue(id)
  val visible=layout?.isVisible(id,child.visible,child.editable) ?: child.visible
  if(visible || editing && child.editable)key(id){
   holder.SaveableStateProvider(id){
    if(editing && child.editable){
     val tools:@Composable (CubeStyle,Color)->Unit = {childStyle,ink->EditTools(id,child.title ?: child.name,visible,childStyle,tracker,ids,{layout.setVisible(id,it)},{target->layout.move(groupKey,ids,id,target)},ink)}
     Box(Modifier.fillMaxWidth().onGloballyPositioned{tracker.record(id,it.positionInRoot().y,it.size.height.toFloat())}){
      Render(child,open,viewportPx=viewportPx,states=states,layout=layout,editTools=tools,shown=visible)
     }
    }else {
     // Record protected, visible siblings as drop positions as well; they cannot be hidden or dragged directly.
     Box(Modifier.fillMaxWidth().then(if(editing)Modifier.onGloballyPositioned{tracker.record(id,it.positionInRoot().y,it.size.height.toFloat())}else Modifier)){
      Render(child,open,viewportPx=viewportPx,states=states,layout=layout)
     }
    }
   }
  }
 }
}

@Composable private fun RenderData(d:Cube.Data,f:Cube.Format) {
 val style=LocalCubeStyle.current
 when(d) {
  is Cube.Data.Label -> Fit(d.value(),f,Modifier.heightOnGrid(style.rowHeight))
  is Cube.Data.Input -> {
   var value by rememberSaveable {mutableStateOf(d.initial)}
   Fit(d.label,f,Modifier.heightOnGrid(style.rowHeight))
   Surface(shape=LocalCubeStyle.current.shape,color=LocalCubeStyle.current.surfaceColor) {
    Box(Modifier.fillMaxWidth().heightOnGrid(style.rowHeight).padding(horizontal=style.spaceFor(2),vertical=style.spaceFor()),contentAlignment=Alignment.CenterStart) {
     BasicTextField(value,{value=it;d.onChange(it)},Modifier.fillMaxWidth(),textStyle=TextStyle(fontFamily=f.font,textAlign=f.align,fontSize=f.maxSp.sp,color=MaterialTheme.colorScheme.onSurface))
    }
   }
  }
  is Cube.Data.Confirm -> {
   var checked by rememberSaveable {mutableStateOf(false)}
   var value by rememberSaveable {mutableStateOf("")}
   Fit(d.label,f,Modifier.heightOnGrid(style.rowHeight))
   Row(verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.height(style.heightFor()),contentAlignment=Alignment.Center){Checkbox(checked,{checked=it})}
    OutlinedTextField(value,{value=it},Modifier.weight(1f).height(style.heightFor()),singleLine=true,shape=LocalCubeStyle.current.shape,colors=OutlinedTextFieldDefaults.colors(focusedContainerColor=LocalCubeStyle.current.surfaceColor,unfocusedContainerColor=LocalCubeStyle.current.surfaceColor))
    Button(onClick={d.onConfirm(checked,value)},modifier=Modifier.height(style.heightFor()),shape=CubeCornerShape){Text("OK")}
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
private class MatLeftMenuPositionProvider(private val gapPx:Int) : PopupPositionProvider {
 override fun calculatePosition(anchorBounds:IntRect,windowSize:IntSize,layoutDirection:LayoutDirection,popupContentSize:IntSize):IntOffset {
  val x=(anchorBounds.left-popupContentSize.width-gapPx).coerceIn(0,(windowSize.width-popupContentSize.width).coerceAtLeast(0))
  val y=(anchorBounds.top+(anchorBounds.height-popupContentSize.height)/2).coerceIn(0,(windowSize.height-popupContentSize.height).coerceAtLeast(0))
  return IntOffset(x,y)
 }
}
