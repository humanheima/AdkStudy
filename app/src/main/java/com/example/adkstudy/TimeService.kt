package com.example.adkstudy

import android.icu.text.SimpleDateFormat
import com.google.adk.kt.annotations.Param
import com.google.adk.kt.annotations.Tool
import java.util.Locale

/**
 * Created by dumingwei on 2026/07/04
 * Desc: 
 */
class TimeService {

    val timeFormat  = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    @Tool
    fun getCurrentTime( @Param("要查询的城市的名字")city:String): Map<String, String> {
        val timeMap = mutableMapOf<String, String>()
        timeMap["city"] = city
        timeMap["time"] = formatedTime()
        return timeMap

    }

    private fun formatedTime(): String {
        // 格式化时间的逻辑
        return timeFormat.format(System.currentTimeMillis())
    }
}