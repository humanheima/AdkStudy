package com.example.adkstudy

import android.icu.text.SimpleDateFormat
import android.util.Log
import com.google.adk.kt.annotations.Param
import com.google.adk.kt.annotations.Tool
import java.util.Locale

/**
 * Created by dumingwei on 2026/07/04
 * Desc: 
 */
class MultiToolService {

    private val TAG = "TimeService"

    val timeFormat  = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    @Tool
    fun getCurrentTime( @Param("要查询的城市的名字")city:String): Map<String, String> {
        val timeMap = mutableMapOf<String, String>()
        timeMap["city"] = city
        timeMap["time"] = formatedTime()
        return timeMap

    }

    @Tool
    fun getWeather(
        @Param("The name of the city for which to retrieve the 天气预报") city: String,
    ): Map<String, String> {
        Log.d(TAG, "getWeather: city = $city")
        return if (city.lowercase() == "shanghai") {
            mapOf(
                "status" to "success",
                "report" to "The weather of shanghai is sunny with a temperature of " +
                        "25 degrees Celsius (78 degrees Fahrenheit) is good，haha",
            )
        } else {
            mapOf(
                "status" to "error",
                "report" to "Weather information for $city is not available.",
            )
        }
    }

    private fun formatedTime(): String {
        // 格式化时间的逻辑
        return timeFormat.format(System.currentTimeMillis())
    }
}