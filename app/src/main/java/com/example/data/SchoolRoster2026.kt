package com.example.data

import android.content.Context
import com.example.R
import org.json.JSONArray

data class RosterSeedEntry(
  val id: String,
  val schoolClass: String,
  val roll: String,
  val name: String,
  val father: String,
  val phone: String,
  val admissionDate: String,
)

object SchoolRoster2026 {
  fun loadFromRaw(context: Context): List<RosterSeedEntry> {
    val jsonText =
      context.resources
        .openRawResource(R.raw.students_2026)
        .bufferedReader(Charsets.UTF_8)
        .use { it.readText() }
    val array = JSONArray(jsonText)
    return buildList(array.length()) {
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        add(
          RosterSeedEntry(
            id = obj.getString("id"),
            schoolClass = obj.getString("c"),
            roll = obj.getString("r"),
            name = obj.getString("n"),
            father = obj.optString("f", ""),
            phone = obj.optString("p", ""),
            admissionDate = obj.optString("d", "2026-01-01"),
          )
        )
      }
    }
  }
}
