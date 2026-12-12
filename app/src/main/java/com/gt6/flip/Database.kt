package com.gt6.flip

import android.content.Context
import org.json.JSONArray

object Database {
    fun load(context: Context): List<Car> {
        val data=JSONArray(context.assets.open("vehicles.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        val cars=(0 until data.length()).map { i ->
            val c=data.getJSONObject(i)
            val gears=c.getJSONArray("gears"); val bounds=c.getJSONArray("bounds")
            fun milli(key: String) = c.optDouble(key,0.0).let { if(it.isFinite()) Gearbox.milli(it) else 0 }
            Car(c.getInt("id"),c.getString("name"),c.getString("brand"),c.optInt("rpm",0),milli("lo"),milli("hi"),c.optDouble("auto",0.0),
                (0 until gears.length()).map { Gearbox.milli(gears.getDouble(it)) },c.getInt("count"),
                (0 until bounds.length()).map { val b=bounds.getJSONArray(it); Gearbox.milli(b.getDouble(0))..Gearbox.milli(b.getDouble(1)) })
        }
        check(cars.size==1247 && cars.map{it.id}.distinct().size==cars.size)
        check(cars.count{it.supported}==1239 && cars.sumOf{it.bounds.size}==7040)
        return cars
    }
}
