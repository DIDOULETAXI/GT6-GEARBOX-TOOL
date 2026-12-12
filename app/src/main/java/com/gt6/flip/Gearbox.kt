package com.gt6.flip

import java.util.Locale
import kotlin.math.*

data class Car(val id: Int, val name: String, val brand: String, val rpm: Int,
    val lo: Int, val hi: Int, val auto: Double, val gears: List<Int>, val count: Int,
    val bounds: List<IntRange>) {
    val supported: Boolean get() = rpm > 0 && auto.isFinite() && auto > 0 && lo > 0 && hi >= lo &&
        gears.size == count && count > 1 && gears.all { it > 0 } && bounds.size == count &&
        bounds.indices.all { bounds[it].first > 0 && gears[it] in bounds[it] }
}
object Gearbox {
    fun milli(x: Double) = floor(x * 1000.0 + 0.5).toInt()
    fun ratio(x: Int) = x / 1000.0
    fun speeds(car: Car, final: Int, ratios: List<Int>): List<Double> {
        if (!car.supported) return emptyList()
        require(final in car.lo..car.hi && ratios.size == car.count && ratios.indices.all { ratios[it] in car.bounds[it] })
        val base = car.auto * ratio(car.hi) * ratio(car.gears.last())
        return ratios.map { base / ratio(final) / ratio(it) }
    }
    fun shift(car: Car, ratios: List<Int>, i: Int): Double =
        if (i < ratios.lastIndex) car.rpm.toDouble() * ratio(ratios[i+1]) / ratio(ratios[i]) else car.rpm.toDouble()
    fun displaySpeed(kmh: Double, mph: Boolean) = if (mph) kmh / 1.609344 else kmh
    fun fmt(value: Double, decimals: Int = 3): String = if (value.isFinite()) String.format(Locale.US, "%.${decimals}f", value) else "—"
    fun fmtRatio(value: Int) = fmt(ratio(value))
    fun clamp(value: Int, bounds: IntRange) = value.coerceIn(bounds.first,bounds.last)
}

/** Coordinates in dp: same scaling/label placement as validated Preview 13. */
data class ChartLayout(val width: Double, val maxSpeed: Int, val maxRpm: Int, val rows: Int, val gearX: List<Double>) {
    val left = 43.0; val right = 18.0; val top = 22.0; val plotHeight = 340.0
    val bottom get() = top + plotHeight
    val height get() = bottom + 24 + (rows-1)*17
    val rpmLabelStep: Int get() = if (maxRpm > 10000) 1000 else 500
    fun x(v: Double) = left+(width-left-right)*v/maxSpeed
    fun y(v: Double) = top+plotHeight*(1-v/maxRpm)
    fun labelY(v: Int) = bottom+15+(v/50%rows)*17
    companion object {
        fun make(width: Double, rpm: Int, speeds: List<Double>, scale: Double): ChartLayout {
            val w = max(160.0,width)
            val maxSpeed = max(50,ceil(max(scale,speeds.maxOrNull() ?: 0.0)/50).toInt()*50)
            val maxRpm = max(500,ceil(rpm/500.0).toInt()*500)
            val plotW=w-61
            val rows=max(1,ceil((maxSpeed.toString().length*7+4)/(plotW*50/maxSpeed)).toInt())
            val x=speeds.map { 43+plotW*it/maxSpeed }.toMutableList()
            val order=x.indices.sortedWith(compareBy<Int>{x[it]}.thenBy{it})
            order.forEachIndexed { j,i -> x[i]=max(x[i],if(j==0)43.0 else x[order[j-1]]+11) }
            for(j in order.indices.reversed()) { val i=order[j]; x[i]=min(x[i],if(j==order.lastIndex)w-18 else x[order[j+1]]-11) }
            return ChartLayout(w,maxSpeed,maxRpm,rows,x)
        }
    }
}
