package com.gt6.flip

import android.content.Context
import android.content.res.Configuration
import android.graphics.*
import android.view.View
import android.widget.ScrollView
import android.view.MotionEvent
import kotlin.math.*

internal val GEAR_PALETTE = intArrayOf(
    0xFF258CE8.toInt(), 0xFF42B85B.toInt(), 0xFFDFC53C.toInt(), 0xFFED8B32.toInt(),
    0xFFBEFF00.toInt(), 0xFF65D8ED.toInt(), 0xFFFF48DF.toInt(), 0xFFD8A5E8.toInt()
)

class ChartModeButton(context: Context, private val colored:Boolean):View(context) {
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    init {
        isClickable=true;isFocusable=true
        contentDescription=if(colored) "Color gear chart" else "Original gear chart"
        importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_YES
    }
    override fun onDraw(canvas:Canvas){
        super.onDraw(canvas)
        val d=resources.displayMetrics.density
        val w=width.toFloat();val h=height.toFloat()
        paint.strokeWidth=1.8f*d;paint.strokeCap=Paint.Cap.ROUND
        for(i in 0..3){
            paint.color=if(colored)GEAR_PALETTE[i] else Color.rgb(183,183,183)
            val x=w/2f+(i-1.5f)*6f*d
            canvas.drawLine(x-2.5f*d,h/2f+5.5f*d,x+2.5f*d,h/2f-5.5f*d,paint)
        }
    }
}

class GearChartView(context: Context):View(context) {
    private val d get()=resources.displayMetrics.density
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    private var rpm=0
    private var speeds:List<Double> = emptyList()
    private var scale=0.0
    private var colored=false
    private var exact=false
    private var downshift=false
    fun setLabels(exact:Boolean,downshift:Boolean){if(this.exact!=exact||this.downshift!=downshift){this.exact=exact;this.downshift=downshift;requestLayout();invalidate()}}
    fun setColored(value:Boolean){if(colored!=value){colored=value;invalidate()}}
    private fun gearColor(i:Int)=if(colored)GEAR_PALETTE[i%GEAR_PALETTE.size] else if(i==speeds.lastIndex)GREEN else BLUE
    private var lastLayout:ChartLayout?=null
    init{contentDescription="Gear chart";importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_YES}
    fun setData(rpm:Int,speeds:List<Double>,scale:Double){this.rpm=rpm;this.speeds=speeds;this.scale=scale
        val next=if(rpm>0&&speeds.isNotEmpty()&&width>0)ChartLayout.make(width/d.toDouble(),rpm,speeds,scale)else null
        if(exact||next?.height!=lastLayout?.height)requestLayout();lastLayout=next;invalidate()
    }
    private fun exactLanes(l:ChartLayout):List<Triple<Int,Double,Int>>{
        p.textSize=10f;p.typeface=Typeface.DEFAULT_BOLD
        val result=mutableListOf<Triple<Int,Double,Int>>()
        // Permanent stagger: odd gears on the first row, even gears on the second.
        // Shift horizontally if same-row labels approach each other; never add a row.
        for(lane in 0..1){
            val order=speeds.indices.filter{it%2==lane}.sortedBy{speeds[it]}
            if(order.isEmpty())continue
            val half=order.map{p.measureText(Gearbox.fmt(speeds[it],1))/2.0+2.0}
            val pos=order.mapIndexed{j,i->l.x(speeds[i]).coerceIn(half[j],l.width-half[j])}.toMutableList()
            for(j in 1 until pos.size)pos[j]=max(pos[j],pos[j-1]+half[j-1]+half[j])
            pos[pos.lastIndex]=min(pos.last(),l.width-half.last())
            for(j in pos.lastIndex-1 downTo 0)pos[j]=min(pos[j],pos[j+1]-half[j+1]-half[j])
            // Normal handset widths accommodate four labels per row.
            // If an unusually narrow window cannot, keep the same two rows and distribute centers.
            if(pos.first()<half.first()){
                val available=l.width-half.first()-half.last()
                if(pos.size>1)for(j in pos.indices)pos[j]=half.first()+available*j/pos.lastIndex
            }
            order.forEachIndexed{j,i->result.add(Triple(i,pos[j],lane))}
        }
        return result.sortedBy{it.first}
    }
    private fun exactHeight(l:ChartLayout)=l.bottom+39.0
    override fun onMeasure(widthMeasureSpec:Int,heightMeasureSpec:Int){val w=MeasureSpec.getSize(widthMeasureSpec);val layout=if(rpm>0&&speeds.isNotEmpty())ChartLayout.make(w/d.toDouble(),rpm,speeds,scale)else null;lastLayout=layout;setMeasuredDimension(w,ceil(((if(layout==null)0.0 else if(exact)exactHeight(layout) else layout.height))*d).toInt())}
    override fun onDraw(canvas:Canvas){super.onDraw(canvas);if(rpm<=0||speeds.isEmpty())return
        val l=ChartLayout.make(width/d.toDouble(),rpm,speeds,scale);lastLayout=l;canvas.save();canvas.scale(d,d)
        fun line(x1:Double,y1:Double,x2:Double,y2:Double,color:Int,thick:Float=1f,dash:FloatArray?=null,alpha:Int=255){p.style=Paint.Style.STROKE;p.color=color;p.alpha=alpha;p.strokeWidth=thick;p.pathEffect=dash?.let{DashPathEffect(it,0f)};canvas.drawLine(x1.toFloat(),y1.toFloat(),x2.toFloat(),y2.toFloat(),p);p.pathEffect=null;p.alpha=255}
        fun label(s:String,x:Double,y:Double,color:Int,size:Float=11f,bold:Boolean=false,align:Paint.Align=Paint.Align.CENTER,outline:Boolean=false){p.color=color;p.textSize=size;p.typeface=if(bold)Typeface.DEFAULT_BOLD else Typeface.DEFAULT;p.textAlign=align;p.pathEffect=null;p.alpha=255;if(outline){p.style=Paint.Style.STROKE;p.strokeWidth=2f;p.strokeJoin=Paint.Join.ROUND;p.color=PANEL;canvas.drawText(s,x.toFloat(),y.toFloat(),p)};p.style=Paint.Style.FILL;p.color=color;canvas.drawText(s,x.toFloat(),y.toFloat(),p)}
        val grid=Color.rgb(69,69,69);val tick=Color.rgb(140,140,140);val axis=Color.rgb(183,183,183);val portrait=resources.configuration.orientation==Configuration.ORIENTATION_PORTRAIT
        for(v in 0..l.maxSpeed step 50){val x=l.x(v.toDouble());line(x,l.top,x,l.bottom,grid);if(portrait&&!exact)line(x,l.bottom,x,l.labelY(v)-10,tick)}
        if(!exact)for(v in 0..l.maxSpeed step 50)label(v.toString(),l.x(v.toDouble()),l.labelY(v),axis,outline=true)
        val limiterColor=Color.rgb(255,51,51);val limiterY=l.y(rpm.toDouble())
        for(v in 0..l.maxRpm step 500){val y=l.y(v.toDouble());line(l.left,y,l.width-l.right,y,grid);if(!exact&&v%l.rpmLabelStep==0&&abs(y-limiterY)>=14.0)label(v.toString(),l.left-5,y+4,axis,align=Paint.Align.RIGHT)}
        speeds.forEachIndexed{i,v->val c=gearColor(i);line(l.x(v),l.y(rpm.toDouble()),l.x(v),l.bottom,c,dash=floatArrayOf(3f,4f),alpha=166)}
        // Guides end at the start of the receiving gear, not at the rev limiter.
        for(i in 0 until speeds.lastIndex){
            val v=speeds[i];val next=speeds[i+1]
            if(v>0.0&&next>=v){
                val x=l.x(v);val y=l.y(rpm*v/next)
                line(l.left,y,x,y,if(colored)gearColor(i+1) else Color.rgb(160,165,172),.9f,floatArrayOf(3f,3f))
                if(!colored)line(x,l.y(rpm.toDouble()),x,y,axis,dash=floatArrayOf(4f,4f))
            }
        }
        speeds.forEachIndexed{i,v->
            val start=if(i==0)0.0 else min(v,speeds[i-1]);val c=gearColor(i);val x=l.x(v);val y=l.y(rpm.toDouble())
            line(l.x(start),l.y(rpm*start/v),x,y,c,2f)
            if(!colored){p.style=Paint.Style.FILL;p.color=c;canvas.drawCircle(x.toFloat(),y.toFloat(),2.5f,p)}
            if(abs(l.gearX[i]-x)>.5)line(x,l.top-3,l.gearX[i],l.top-6,c)
            label((i+1).toString(),l.gearX[i],l.top-8,c,12f,true)
        }
        line(l.left,limiterY,l.width-l.right,limiterY,limiterColor,1.8f)
        label(rpm.toString(),l.left-5,limiterY+4,limiterColor,11f,true,Paint.Align.RIGHT,true)
        for(i in 0 until speeds.lastIndex){
            val v=speeds[i];val next=speeds[i+1]
            if(v>0.0&&next>=v){
                p.style=Paint.Style.FILL;p.color=limiterColor
                canvas.drawCircle(l.x(v).toFloat(),l.y(rpm*v/next).toFloat(),2.3f,p)
            }
        }
        // Allocate labels without overlapping adjacent text; leaders retain exact coordinates.
        data class Mark(val coordinate:Double,val value:String,val color:Int)
        fun packed(marks:List<Mark>,low:Double,high:Double,gap:Double):List<Pair<Mark,Double>>{
            val sorted=marks.sortedBy{it.coordinate}
            if(sorted.isEmpty())return emptyList()
            val step=min(gap,(high-low)/max(1,sorted.lastIndex))
            val pos=sorted.map{it.coordinate.coerceIn(low,high)}.toMutableList()
            for(i in 1 until pos.size)pos[i]=max(pos[i],pos[i-1]+step)
            pos[pos.lastIndex]=min(pos.last(),high)
            for(i in pos.lastIndex-1 downTo 0)pos[i]=min(pos[i],pos[i+1]-step)
            return sorted.indices.map{sorted[it] to pos[it]}
        }
        if(exact){
            for((i,x,lane) in exactLanes(l)){
                val coordinate=l.x(speeds[i]);val c=gearColor(i);val y=l.bottom+14+lane*16
                val end=y-11
                val dash=floatArrayOf(3f,4f)
                line(coordinate,l.bottom,coordinate,end,c,1f,dash,alpha=210)
                if(abs(x-coordinate)>.5)line(coordinate,end,x,end,c,1f,dash,alpha=210)
                label(Gearbox.fmt(speeds[i],1),x,y,c,10f,true,outline=true)
            }
            val ys=mutableListOf<Mark>()
            for(i in 0 until speeds.lastIndex){
                val v=speeds[i];val next=speeds[i+1]
                if(v>0&&next>=v)ys.add(Mark(l.y(rpm*v/next),Gearbox.fmt(rpm*v/next,0),if(colored)gearColor(i+1) else axis))
            }
            // Keep each receiving gear's value and colour, even when rounded values coincide.
            for((m,y) in packed(ys,limiterY+16.0,l.bottom-4,15.0)){
                line(l.left-3,y,l.left,m.coordinate,m.color,.9f,floatArrayOf(3f,3f),alpha=220)
                label(m.value,l.left-5,y+3.5,m.color,10f,true,Paint.Align.RIGHT,true)
            }
        }
        if(downshift){
            data class Annotation(val pointX:Double,val pointY:Double,val textX:Double,val baseline:Double,val text:String)
            val annotations=mutableListOf<Annotation>()
            // Fixed ascending staircase, independent of final ratio or the positions of red points.
            // Every receiving gear retains its own row; all rows stay within the chart.
            for(i in 0 until speeds.lastIndex){
                val v=speeds[i];val next=speeds[i+1]
                if(v<=0.0||next<v)continue
                val pointX=l.x(v);val pointY=l.y(rpm*v/next)
                val s="↓ "+Gearbox.fmt(v,1)
                p.textSize=11f;p.typeface=Typeface.DEFAULT_BOLD
                val half=p.measureText(s).toDouble()/2.0+2.0
                val left=l.left+half+2;val right=l.width-half-2
                val preferred=pointX+19.0
                val textX=if(preferred<=right)preferred.coerceAtLeast(left) else (pointX-19.0).coerceIn(left,right)
                val baseline=l.bottom-55.0-i*30.0
                annotations.add(Annotation(pointX,pointY,textX,baseline,s))
            }
            // Draw the diagonal leaders before the labels and redraw red points above them.
            for(a in annotations){
                val tx=a.textX
                val ty=if(a.baseline-11.0>=a.pointY)a.baseline-11.0 else a.baseline+3.0
                val dx=tx-a.pointX;val dy=ty-a.pointY
                val length=hypot(dx,dy)
                if(length>3.0)line(a.pointX+dx*3.0/length,a.pointY+dy*3.0/length,tx,ty,Color.WHITE,.8f,alpha=195)
            }
            for(a in annotations){
                p.style=Paint.Style.FILL;p.color=limiterColor;p.alpha=255
                canvas.drawCircle(a.pointX.toFloat(),a.pointY.toFloat(),2.3f,p)
                label(a.text,a.textX,a.baseline,Color.WHITE,11f,true,outline=true)
            }
        }
        canvas.restore()
    }
}

class ScrollFader(context:Context,private val scroll:ScrollView):View(context){
    private val p=Paint(Paint.ANTI_ALIAS_FLAG);private val d get()=resources.displayMetrics.density
    private var active=-1;private var offset=0f
    private fun maxScroll()=max(0,(scroll.getChildAt(0)?.height?:0)-scroll.height)
    private fun grip()=min(height.toFloat(),max(54*d,height.toFloat()*scroll.height/max(1,scroll.getChildAt(0)?.height?:1)))
    private fun travel()=max(0f,height-grip())
    private fun pos()=if(maxScroll()>0)travel()*scroll.scrollY/maxScroll() else 0f
    init {contentDescription="Scroll page";isFocusable=true;isClickable=true;importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_YES}
    override fun onDraw(c:Canvas){if(maxScroll()<=0)return;val x=width/2f;p.shader=null;p.color=Color.rgb(41,41,41);p.style=Paint.Style.FILL;c.drawRoundRect(x-1.5f*d,0f,x+1.5f*d,height.toFloat(),2*d,2*d,p)
        val top=pos();val bottom=top+grip();val left=2*d;val right=width-2*d
        p.shader=LinearGradient(left,0f,right,0f,intArrayOf(Color.rgb(65,65,65),Color.rgb(133,133,133),Color.rgb(81,81,81)),floatArrayOf(0f,.48f,1f),Shader.TileMode.CLAMP);c.drawRoundRect(left,top,right,bottom,4*d,4*d,p);p.shader=null;p.style=Paint.Style.STROKE;p.strokeWidth=d;p.color=Color.rgb(119,119,119);c.drawRoundRect(left,top,right,bottom,4*d,4*d,p);val cy=(top+bottom)/2;for(i in -1..1){p.color=Color.rgb(37,37,37);c.drawLine(x-3*d,cy+i*4*d,x+3*d,cy+i*4*d,p);p.color=Color.rgb(170,170,170);c.drawLine(x-3*d,cy+i*4*d+d,x+3*d,cy+i*4*d+d,p)};p.style=Paint.Style.FILL
    }
    private fun seek(y:Float){val t=travel();if(t>0)scroll.scrollTo(0,((y-offset).coerceIn(0f,t)/t*maxScroll()).roundToInt());invalidate()}
    override fun performClick():Boolean {super.performClick();return true}
    override fun onTouchEvent(e:MotionEvent):Boolean{if(maxScroll()<=0)return false;when(e.actionMasked){MotionEvent.ACTION_DOWN->{active=e.getPointerId(0);parent.requestDisallowInterceptTouchEvent(true);val y=e.y;offset=if(y>=pos()&&y<=pos()+grip())y-pos() else grip()/2;seek(y);return true};MotionEvent.ACTION_MOVE->{val i=e.findPointerIndex(active);if(i>=0)seek(e.getY(i));return true};MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{active=-1;parent.requestDisallowInterceptTouchEvent(false);if(e.actionMasked==MotionEvent.ACTION_UP)performClick();return true};MotionEvent.ACTION_POINTER_UP->{if(e.getPointerId(e.actionIndex)==active)active=-1;return true}};return true}
    override fun onKeyDown(keyCode:Int,event:android.view.KeyEvent):Boolean {val step=when(keyCode){android.view.KeyEvent.KEYCODE_DPAD_UP->-40*d;android.view.KeyEvent.KEYCODE_DPAD_DOWN->40*d;else->return super.onKeyDown(keyCode,event)};scroll.scrollBy(0,step.roundToInt());return true}
}
