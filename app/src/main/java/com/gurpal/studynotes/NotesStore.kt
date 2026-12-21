package com.gurpal.studynotes

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Note(val time: Long, val image: String, val text: String)

object NotesStore {
    private fun dir(c: Context) = File(c.filesDir, "notes").apply { mkdirs() }
    private fun index(c: Context) = File(dir(c), "index.json")

    fun imageFile(c: Context, name: String) = File(dir(c), name)

    @Synchronized
    fun add(c: Context, note: Note) {
        val all = load(c).toMutableList()
        all.add(note)
        val arr = JSONArray()
        all.forEach {
            arr.put(JSONObject().put("time", it.time).put("image", it.image).put("text", it.text))
        }
        index(c).writeText(arr.toString())
    }

    @Synchronized
    fun load(c: Context): List<Note> {
        val f = index(c)
        if (!f.exists()) return emptyList()
        val a = JSONArray(f.readText())
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Note(o.getLong("time"), o.getString("image"), o.getString("text"))
        }
    }
}
