package com.gt6.flip

import android.app.Activity
import android.app.Dialog
import android.app.AlertDialog
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.*
import java.text.Collator
import java.util.Locale
import kotlin.math.*

internal val PANEL=Color.rgb(28,28,28)
internal val WHITE=Color.rgb(247,247,247)
internal val MUTED=Color.rgb(169,169,169)
internal val GREEN=Color.rgb(0,184,79)
internal val RED=Color.rgb(243,90,97)
internal val BLUE=Color.rgb(54,137,220)
internal val LINE=Color.rgb(65,65,65)
internal const val MATCH=-1
internal const val WRAP=-2

class MainActivity : Activity() {
    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int)= (v*density+0.5f).toInt()
    private val compact get() = resources.configuration.screenWidthDp <=350
    private lateinit var cars: List<Car>
    private lateinit var current: Car
    private var final=0
    private var ratios= mutableListOf<Int>()
    private var mph=false
    private var chartColored=false
    private var chartExact=false
    private var chartDownshift=false
    private lateinit var exactButton:Button
    private lateinit var downshiftButton:Button
    private lateinit var originalChartButton:ChartModeButton
    private lateinit var colorChartButton:ChartModeButton
    private lateinit var scroll: ScrollView
    private lateinit var leftFader: ScrollFader
    private lateinit var rightFader: ScrollFader
    private lateinit var brandButton: TextView
    private lateinit var carButton: TextView
    private lateinit var rpmText: TextView
    private lateinit var kmButton: Button
    private lateinit var mphButton: Button
    private lateinit var status: TextView
    private lateinit var flipFinal: TextView
    private lateinit var flipAuto: TextView
    private lateinit var flipResult: TextView
    private lateinit var gearList: LinearLayout
    private lateinit var reset: Button
    private lateinit var chartUnit: TextView
    private lateinit var chart: GearChartView
    private lateinit var finalValue: TextView
    private lateinit var topValue: TextView
    private lateinit var finalMin: TextView
    private lateinit var finalMax: TextView
    private lateinit var finalControl: AdjustControl
    private val gearRows= mutableListOf<GearRow>()
    private val collator=Collator.getInstance(Locale.US)
    private val brands get()=cars.map{it.brand}.distinct().sortedWith { a,b -> collator.compare(a,b) }
    private fun models(brand:String)=cars.filter{it.brand==brand}.sortedWith{a,b->collator.compare(a.name,b.name)}

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor=Color.BLACK; window.navigationBarColor=Color.BLACK
        cars=Database.load(this)
        mph=getPreferences(MODE_PRIVATE).getBoolean("mph",false)
        chartColored=getPreferences(MODE_PRIVATE).getBoolean("chartColored",false)
        chartExact=getPreferences(MODE_PRIVATE).getBoolean("chartExact",false)
        chartDownshift=getPreferences(MODE_PRIVATE).getBoolean("chartDownshift",false)
        current=cars.find{it.id==savedInstanceState?.getInt("carId")} ?: models(brands.first()).first()
        final=current.hi;ratios=current.gears.toMutableList()
        if(current.supported && savedInstanceState!=null){
            final=savedInstanceState.getInt("final",current.hi).coerceIn(current.lo,current.hi)
            savedInstanceState.getIntArray("ratios")?.takeIf{it.size==current.count && it.indices.all{i->it[i] in current.bounds[i]}}?.let{ratios=it.toMutableList()}
        }
        makeScreen(); loadFields(); refresh()
        scroll.post { scroll.scrollTo(0,savedInstanceState?.getInt("scrollY",0)?:0); updateFaders() }
    }
    override fun onSaveInstanceState(outState:Bundle) {
        outState.putInt("carId",current.id);outState.putInt("final",final);outState.putIntArray("ratios",ratios.toIntArray());outState.putInt("scrollY",scroll.scrollY)
        super.onSaveInstanceState(outState)
    }
    private fun shape(color:Int, radius:Int=9, stroke:Int?=null): GradientDrawable=GradientDrawable().apply {
        setColor(color);cornerRadius=dp(radius).toFloat(); if(stroke!=null)setStroke(dp(1),stroke)
    }
    private fun neutralBackground(radius:Int=9, fill:Int=Color.TRANSPARENT, border:Int=Color.rgb(85,85,85))=StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed),shape(Color.rgb(56,56,56),radius,border))
        addState(intArrayOf(android.R.attr.state_focused),shape(fill,radius,MUTED))
        addState(intArrayOf(),shape(fill,radius,border))
    }
    private fun text(s:String="", size:Float=14f, color:Int=WHITE, bold:Boolean=false, gravity:Int=Gravity.START or Gravity.CENTER_VERTICAL)=TextView(this).apply {
        text=s;textSize=size;setTextColor(color);this.gravity=gravity;includeFontPadding=false
        if(bold)setTypeface(Typeface.DEFAULT,Typeface.BOLD)
        fontFeatureSettings="tnum"; maxLines=1
    }
    private fun button(s:String,size:Float=14f, radius:Int=18, desc:String=s, action:()->Unit)=Button(this).apply {
        text=s;textSize=size;setTextColor(WHITE);isAllCaps=false;setTypeface(Typeface.DEFAULT,Typeface.BOLD);gravity=Gravity.CENTER
        minWidth=0;minimumWidth=0;minHeight=0;minimumHeight=0;setPadding(0,0,0,0);includeFontPadding=false
        stateListAnimator=null;background=neutralBackground(radius);contentDescription=desc;setOnClickListener{action()}
    }
    private fun vertical()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
    private fun horizontal()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
    private fun LinearLayout.add(v:View,w:Int=MATCH,h:Int=WRAP,weight:Float=0f){addView(v,LinearLayout.LayoutParams(if(w<0)w else dp(w),if(h<0)h else dp(h),weight))}
    private fun LinearLayout.gap(h:Int){add(View(this@MainActivity),MATCH,h)}
    private fun LinearLayout.space(w:Int){add(View(this@MainActivity),w,1)}
    private fun LinearLayout.rule(){add(View(this@MainActivity).apply{setBackgroundColor(LINE)},MATCH,1)}
    private fun card(parent:LinearLayout)=vertical().apply {
        background=shape(PANEL,16,Color.rgb(52,52,52));val pad=dp(if(compact)10 else 14);setPadding(pad,dp(14),pad,dp(14));parent.add(this);parent.gap(12)
    }
    private fun field(parent:LinearLayout, title:String, click:()->Unit):TextView {
        parent.add(text(title,13f,MUTED,true));parent.gap(6)
        val row=horizontal().apply {background=neutralBackground(9,Color.rgb(37,37,37),Color.rgb(64,64,64));setPadding(dp(9),0,dp(9),0);isClickable=true;isFocusable=true;setOnClickListener{click()}}
        val label=text(size=14f).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END};row.add(label,0,MATCH,1f);row.add(text("▾",15f,MUTED),16,MATCH);parent.add(row,MATCH,46);return label
    }
    private fun choose(title:String, labels:List<String>, selected:Int, action:(Int)->Unit) {
        AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(labels.toTypedArray(),selected){dialog,which->dialog.dismiss();action(which)}.setNegativeButton("Cancel",null).show()
    }
    private fun makeScreen(){
        val root=FrameLayout(this).apply{setBackgroundColor(Color.BLACK)}
        scroll=ScrollView(this).apply{isVerticalScrollBarEnabled=false;isHorizontalScrollBarEnabled=false;overScrollMode=View.OVER_SCROLL_NEVER;isFillViewport=true}
        root.addView(scroll,FrameLayout.LayoutParams(MATCH,MATCH))
        val shell=FrameLayout(this)
        scroll.addView(shell,FrameLayout.LayoutParams(MATCH,WRAP))
        val content=vertical().apply { val p=dp(if(compact)17 else 19);setPadding(p,dp(14),p,dp(2)) }
        val maxW=if(resources.configuration.screenWidthDp>920)dp(920) else MATCH
        shell.addView(content,FrameLayout.LayoutParams(maxW,WRAP,Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        val header=horizontal();header.add(text("GT6 Gearbox Tool",19f,WHITE,true),0,36,1f);header.add(button("i",18f,30,"About"){showAbout()},30,30);content.add(header);content.gap(10)
        val carCard=card(content)
        if(resources.configuration.screenWidthDp>520){
            val row=horizontal();val a=vertical();val b=vertical();row.add(a,0,WRAP,1f);row.space(10);row.add(b,0,WRAP,1f);carCard.add(row)
            brandButton=field(a,"Manufacturer"){pickBrand()};carButton=field(b,"Model"){pickCar()}
        }else{
            brandButton=field(carCard,"Manufacturer"){pickBrand()};carCard.gap(10);carButton=field(carCard,"Model"){pickCar()}
        }
        carCard.gap(13);val summary=horizontal();val rpmBlock=horizontal();rpmBlock.add(text("Max. RPM",12f,MUTED,true),WRAP,30);rpmBlock.space(5);rpmText=text(size=13f,bold=true);rpmBlock.add(rpmText,WRAP,30);summary.add(rpmBlock,0,30,1f)
        kmButton=button("km/h",12f,7){setUnit(false)};mphButton=button("mph",12f,7){setUnit(true)};summary.add(kmButton,48,30);summary.add(mphButton,48,30);carCard.add(summary)
        status=text(size=12f,color=Color.rgb(255,202,131)).apply{maxLines=3};carCard.add(status)
        val flip=card(content);flip.add(text("Transmission Flip",15f,WHITE,true));flip.gap(8)
        fun step(n:Int,label:String,color:Int):TextView {val row=horizontal();row.add(text(n.toString(),13f,MUTED,true),25,34);row.add(text(label,13f),0,34,1f);val v=text(size=17f,color=color,bold=true,gravity=Gravity.END or Gravity.CENTER_VERTICAL);row.add(v,WRAP,34);flip.add(row);return v}
        flipFinal=step(1,"Set Final Gear to max",WHITE);flip.rule();flipAuto=step(2,"Set Max. Speed to min",WHITE);flip.rule();flipResult=step(3,"Set Final Gear to",GREEN)
        val gears=card(content);val gt=horizontal();gt.add(text("Gear Ratios",15f,WHITE,true),0,32,1f);reset=button("Reset Flip",13f,20){if(current.supported){ratios=current.gears.toMutableList();refresh()}};gt.add(reset,90,32);gears.add(gt);gears.gap(4);gearList=vertical();gears.add(gearList)
        val chartCard=card(content);val ct=horizontal()
        originalChartButton=ChartModeButton(this,false).apply{setOnClickListener{setChartMode(false)}}
        colorChartButton=ChartModeButton(this,true).apply{setOnClickListener{setChartMode(true)}}
        ct.add(originalChartButton,32,28);ct.space(4);ct.add(colorChartButton,32,28);ct.space(4)
        exactButton=button("Scale",11f,5,"Toggle exact axis values"){chartExact=!chartExact;saveChartLabels()}
        downshiftButton=button("Downshift",11f,5,"Toggle downshift speeds"){chartDownshift=!chartDownshift;saveChartLabels()}
        ct.add(exactButton,44,28);ct.space(4);ct.add(downshiftButton,70,28);ct.space(4)
        chartUnit=text(size=11f,color=MUTED,bold=true,gravity=Gravity.END or Gravity.CENTER_VERTICAL).apply{ellipsize=android.text.TextUtils.TruncateAt.END}
        if(Build.VERSION.SDK_INT>=26)chartUnit.setAutoSizeTextTypeUniformWithConfiguration(8,11,1,android.util.TypedValue.COMPLEX_UNIT_SP)
        ct.add(chartUnit,0,28,1f)
        chartCard.add(ct);chartCard.gap(4);chart=GearChartView(this);chartCard.add(chart)
        updateChartLabels()
        updateChartMode()
        val fc=card(content);val head=horizontal();val a=vertical();val b=vertical();head.add(a,0,WRAP,1f);head.add(b,0,WRAP,1.35f)
        a.add(text("Final Gear",13f,MUTED,true));b.add(text("Top gear speed",13f,MUTED,true,Gravity.END or Gravity.CENTER_VERTICAL));a.gap(8);b.gap(8)
        finalValue=text(size=if(compact)24f else 30f,bold=true);topValue=text(size=if(compact)24f else 30f,color=GREEN,bold=true,gravity=Gravity.END or Gravity.CENTER_VERTICAL);if(Build.VERSION.SDK_INT>=26)topValue.setAutoSizeTextTypeUniformWithConfiguration(15,if(compact)24 else 30,1,android.util.TypedValue.COMPLEX_UNIT_SP)
        a.add(finalValue,MATCH,38);b.add(topValue,MATCH,38);fc.add(head);fc.gap(10)
        finalControl=adjust(fc,38,36,"Final Gear"){v->if(current.supported){final=v.coerceIn(current.lo,current.hi);refresh()}}
        fc.gap(4);val limits=horizontal();finalMin=text(size=13f,color=MUTED,bold=true);finalMax=text(size=13f,color=MUTED,bold=true,gravity=Gravity.END or Gravity.CENTER_VERTICAL);limits.add(finalMin,0,20,1f);limits.add(finalMax,0,20,1f);fc.add(limits)
        leftFader=ScrollFader(this,scroll);rightFader=ScrollFader(this,scroll)
        for((view,gravity) in listOf(leftFader to Gravity.LEFT,rightFader to Gravity.RIGHT)){val lp=FrameLayout.LayoutParams(dp(if(compact)15 else 17),MATCH,gravity or Gravity.TOP);lp.topMargin=dp(8);lp.bottomMargin=dp(8);root.addView(view,lp)}
        scroll.setOnScrollChangeListener{_,_,_,_,_->updateFaders()};shell.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->updateFaders()};root.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->updateFaders()}
        setContentView(root)
        if(Build.VERSION.SDK_INT>=35){root.setOnApplyWindowInsetsListener{v,insets->val bars=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);insets};root.requestApplyInsets()}
    }
    private fun updateFaders(){leftFader.invalidate();rightFader.invalidate()}
    private fun pickBrand(){val items=brands;choose("Manufacturer",items,items.indexOf(current.brand)){select(models(items[it]).first())}}
    private fun pickCar(){val items=models(current.brand);choose("Model",items.map{it.name},items.indexOfFirst{it.id==current.id}){select(items[it])}}
    private fun select(car:Car){current=car;final=car.hi;ratios=car.gears.toMutableList();loadFields();refresh()}
    private fun setUnit(value:Boolean){mph=value;getPreferences(MODE_PRIVATE).edit().putBoolean("mph",value).apply();refresh()}
    private fun setChartMode(value:Boolean){
        chartColored=value
        getPreferences(MODE_PRIVATE).edit().putBoolean("chartColored",value).apply()
        updateChartMode()
    }
    private fun updateChartMode(){
        originalChartButton.isSelected=!chartColored;colorChartButton.isSelected=chartColored
        originalChartButton.background=neutralBackground(5,if(!chartColored)Color.rgb(68,68,68) else Color.TRANSPARENT)
        colorChartButton.background=neutralBackground(5,if(chartColored)Color.rgb(68,68,68) else Color.TRANSPARENT)
        chart.setColored(chartColored)
    }
    private fun saveChartLabels(){getPreferences(MODE_PRIVATE).edit().putBoolean("chartExact",chartExact).putBoolean("chartDownshift",chartDownshift).apply();updateChartLabels()}
    private fun updateChartLabels(){
        exactButton.text=if(chartExact)"Exact" else "Scale";exactButton.isSelected=chartExact;downshiftButton.isSelected=chartDownshift
        exactButton.background=neutralBackground(7,if(chartExact)Color.rgb(68,68,68) else Color.TRANSPARENT)
        downshiftButton.background=neutralBackground(7,if(chartDownshift)Color.rgb(68,68,68) else Color.TRANSPARENT)
        chart.setLabels(chartExact,chartDownshift)
    }
    private fun showAbout(){val dialog=Dialog(this);val body=vertical().apply{background=shape(PANEL,16,LINE);setPadding(dp(20),dp(18),dp(20),dp(16));gravity=Gravity.CENTER};body.add(text("About",15f,WHITE,true,Gravity.CENTER),MATCH,28);body.gap(14);body.add(text("DIDOU__3D",22f,WHITE,true,Gravity.CENTER),MATCH,34);body.add(text("Version 1.6",13f,MUTED,false,Gravity.CENTER),MATCH,25);body.gap(12);body.add(button("Close",14f,9){dialog.dismiss()},MATCH,42);dialog.setContentView(body);dialog.window?.setBackgroundDrawableResource(android.R.color.transparent);dialog.show();dialog.window?.setLayout(dp( min(320,resources.configuration.screenWidthDp-48)),WRAP)}
    private inner class AdjustControl(val bar:SeekBar,val minus:Button,val plus:Button){
        var lo=0;var hi=0
        val value get()=lo+bar.progress
        fun update(min:Int,max:Int,value:Int,enabled:Boolean){lo=min;hi=max;bar.max=maxOf(0,max-min);bar.progress=(value-min).coerceIn(0,bar.max);bar.isEnabled=enabled&&max>min;minus.isEnabled=enabled&&value>min;plus.isEnabled=enabled&&value<max;minus.alpha=if(minus.isEnabled)1f else .35f;plus.alpha=if(plus.isEnabled)1f else .35f}
    }
    private fun adjust(parent:LinearLayout,buttonWidth:Int,height:Int,desc:String,action:(Int)->Unit):AdjustControl {
        val row=horizontal();lateinit var control:AdjustControl
        val minus=button("−",20f,30,"Decrease $desc"){action(control.value-1)}
        val plus=button("+",20f,30,"Increase $desc"){action(control.value+1)}
        val bar=SeekBar(this).apply{
            max=1;progress=0;contentDescription=desc;setPadding(dp(9),0,dp(9),0);splitTrack=false
            progressTintList=ColorStateList.valueOf(WHITE);progressBackgroundTintList=ColorStateList.valueOf(Color.rgb(57,57,57));thumbTintList=null
            thumb=shape(Color.BLACK,20,Color.rgb(82,82,82)).apply{setSize(dp(if(height==36)20 else 17),dp(if(height==36)20 else 17))};thumbOffset=dp(if(height==36)10 else 9);background=null
        }
        control=AdjustControl(bar,minus,plus)
        bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(seekBar:SeekBar,progress:Int,fromUser:Boolean){if(fromUser)action(control.lo+progress)};override fun onStartTrackingTouch(seekBar:SeekBar){};override fun onStopTrackingTouch(seekBar:SeekBar){}})
        row.add(minus,buttonWidth,min(height,buttonWidth));row.space(4);row.add(bar,0,height,1f);row.space(4);row.add(plus,buttonWidth,min(height,buttonWidth));parent.add(row,MATCH,height);return control
    }
    private data class GearRow(val adjustment:AdjustControl,val speed:TextView,val ratio:TextView,val rpm:TextView)
    private fun loadFields(){
        brandButton.text=current.brand;carButton.text=current.name;rpmText.text=String.format(Locale.US,"%,d rpm",current.rpm);status.text="Standard Transmission Flip is not available for this vehicle.";status.visibility=if(current.supported)View.GONE else View.VISIBLE
        gearList.removeAllViews();gearRows.clear()
        if(!current.supported){gearList.add(text("No standard Flip data.",13f,MUTED),MATCH,32);return}
        current.gears.forEachIndexed{i,_->
            if(i>0)gearList.rule();gearList.gap(8);val row=horizontal().apply{gravity=Gravity.TOP};val controls=vertical();val values=vertical().apply{gravity=Gravity.CENTER_HORIZONTAL}
            row.add(text((i+1).toString(),17f,WHITE,true,Gravity.CENTER),if(compact)14 else 16,32);row.space(4);row.add(controls,0,WRAP,1f);row.space(4);row.add(values,if(compact)74 else 84,WRAP)
            val a=adjust(controls,if(compact)25 else 28,32,"Gear ${i+1} ratio"){v->ratios[i]=Gearbox.clamp(v,current.bounds[i]);refresh()}
            val labels=horizontal();val lo=text(Gearbox.fmtRatio(current.bounds[i].first),if(compact)9f else 10f,MUTED,true);val hi=text(Gearbox.fmtRatio(current.bounds[i].last),if(compact)9f else 10f,MUTED,true,Gravity.END or Gravity.CENTER_VERTICAL);val speed=text(size=if(compact)10f else 11f,bold=true,gravity=Gravity.CENTER)
            if(Build.VERSION.SDK_INT>=26)speed.setAutoSizeTextTypeUniformWithConfiguration(8,if(compact)10 else 11,1,android.util.TypedValue.COMPLEX_UNIT_SP)
            labels.add(lo,WRAP,20);labels.add(speed,0,20,1f);labels.add(hi,WRAP,20);controls.add(labels)
            val g=text(size=if(compact)19f else 21f,color=GREEN,bold=true,gravity=Gravity.CENTER);val rpm=text(size=if(compact)10f else 12f,color=RED,bold=true,gravity=Gravity.CENTER);values.add(g,MATCH,32);values.add(rpm,MATCH,20);gearRows.add(GearRow(a,speed,g,rpm));gearList.add(row);gearList.gap(8)
        }
    }
    private fun refresh(){
        val unit=if(mph)"mph" else "km/h";val ok=current.supported
        kmButton.background=neutralBackground(7,if(!mph)Color.rgb(68,68,68) else Color.TRANSPARENT);mphButton.background=neutralBackground(7,if(mph)Color.rgb(68,68,68) else Color.TRANSPARENT)
        kmButton.isSelected=!mph;mphButton.isSelected=mph;chartUnit.text="$unit · rpm"
        finalControl.update(current.lo,current.hi,final,ok);reset.isEnabled=ok;reset.alpha=if(ok)1f else .35f
        flipFinal.text=if(ok)Gearbox.fmtRatio(current.hi) else "—";flipAuto.text=if(ok)Gearbox.fmt(Gearbox.displaySpeed(current.auto,mph),if(mph)1 else 0)+" $unit" else "—";flipResult.text=if(ok)Gearbox.fmtRatio(final) else "—"
        finalValue.text=flipResult.text;finalMin.text=if(current.lo>0)Gearbox.fmtRatio(current.lo) else "—";finalMax.text=if(current.hi>0)Gearbox.fmtRatio(current.hi) else "—"
        if(!ok){topValue.text="—";chart.setData(0,emptyList(),0.0);return}
        val speeds=Gearbox.speeds(current,final,ratios);val display=speeds.map{Gearbox.displaySpeed(it,mph)}
        topValue.text=Gearbox.fmt(display.last(),1)+" $unit"
        gearRows.forEachIndexed{i,r->val b=current.bounds[i];r.adjustment.update(b.first,b.last,ratios[i],true);r.ratio.text=Gearbox.fmtRatio(ratios[i]);r.speed.text=Gearbox.fmt(display[i],1)+" $unit";r.rpm.text=Gearbox.fmt(Gearbox.shift(current,ratios,i),0)+" RPM"}
        chart.setData(current.rpm,display,Gearbox.displaySpeed(max(current.auto*current.hi/current.lo,speeds.maxOrNull()?:0.0),mph))
    }
}
