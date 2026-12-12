import com.gt6.flip.*
import java.io.File
import kotlin.math.abs

fun main(args:Array<String>){
    var count=0;var values=0;val cars=mutableSetOf<Int>();var chartChecks=0
    fun near(a:Double,b:Double) {check(abs(a-b)<1e-8*maxOf(1.0,abs(b))){"$a != $b"};values++}
    fun parse(s:String)=s.split(',').map{it.toDouble()}
    File(args[0]).forEachLine { row ->
        val v=row.split('\t');val id=v[0].toInt();val rpm=v[1].toInt();val auto=v[2].toDouble();val lo=Gearbox.milli(v[3].toDouble());val hi=Gearbox.milli(v[4].toDouble());val final=Gearbox.milli(v[5].toDouble())
        val defaults=parse(v[6]).map(Gearbox::milli);val mins=parse(v[7]).map(Gearbox::milli);val maxs=parse(v[8]).map(Gearbox::milli);val ratios=parse(v[9]).map(Gearbox::milli)
        val bounds=mins.indices.map{mins[it]..maxs[it]};val car=Car(id,"","",rpm,lo,hi,auto,defaults,defaults.size,bounds);check(car.supported);cars+=id;count++
        val actual=Gearbox.speeds(car,final,ratios);val expected=parse(v[10]);val shifts=parse(v[11]);actual.indices.forEach{i->near(actual[i],expected[i]);near(Gearbox.shift(car,ratios,i),shifts[i]);near(Gearbox.displaySpeed(actual[i],true),expected[i]/1.609344);check(Gearbox.clamp(bounds[i].first-1,bounds[i])==bounds[i].first);check(Gearbox.clamp(bounds[i].last+1,bounds[i])==bounds[i].last)}
        for(width in listOf(266.0,320.0,480.0,768.0)){
            val chart=ChartLayout.make(width,rpm,actual,maxOf(auto*hi/lo,actual.maxOrNull()!!));check(chart.plotHeight==340.0);check(chart.maxSpeed%50==0&&chart.maxRpm%500==0);check(chart.rpmLabelStep==if(rpm>10000)1000 else 500);check(chart.gearX.all{it>=chart.left-1e-8&&it<=width-chart.right+1e-8});check(chart.gearX.sorted().zipWithNext().all{it.second-it.first>=10.9999});check(actual.all{chart.x(it)<=width-chart.right+1e-8});chartChecks++
        }
    }
    check(cars.size==1239);check(count==7434)
    println("PASS: ${cars.size} vehicles, $count configurations, $values numeric comparisons, $chartChecks chart layouts.")
}
