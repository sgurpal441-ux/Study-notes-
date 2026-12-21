package com.gurpal.studynotes

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotesActivity : Activity() {

    private val checks = mutableListOf<Pair<CheckBox, Note>>()
    private lateinit var list: LinearLayout

    private val prompt = "Make proper exam notes for the Synergy Engine Cadet " +
        "exam from these screenshots, in order. Keep headings, key points and " +
        "definitions, and redraw or describe every diagram. Do not miss anything."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val wrap = ViewGroup.LayoutParams.WRAP_CONTENT
        val match = ViewGroup.LayoutParams.MATCH_PARENT

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(pad / 2, pad / 2, pad / 2, pad / 2)
        }
        bar.addView(Button(this).apply {
            text = "Send to Claude"
            setOnClickListener { shareSelected() }
        }, LinearLayout.LayoutParams(0, wrap, 1f))
        bar.addView(Button(this).apply {
            text = "Delete ticked"
            setOnClickListener { deleteSelected() }
        }, LinearLayout.LayoutParams(0, wrap, 1f))
        root.addView(bar)

        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, 0, pad, pad)
        }
        root.addView(ScrollView(this).apply { addView(list) },
            LinearLayout.LayoutParams(match, 0, 1f))

        setContentView(root)
        render()
    }

    private fun render() {
        list.removeAllViews()
        checks.clear()
        val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        val notes = NotesStore.load(this)   // oldest first = reading order

        if (notes.isEmpty()) {
            list.addView(TextView(this).apply { text = "No captures yet." })
            return
        }
        notes.forEachIndexed { i, n ->
            val cb = CheckBox(this).apply {
                text = "Page ${i + 1}   ${fmt.format(Date(n.time))}"
                isChecked = true
            }
            checks.add(cb to n)
            list.addView(cb)

            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bmp = BitmapFactory.decodeFile(NotesStore.imageFile(this, n.image).path, opts)
            if (bmp != null) {
                list.addView(ImageView(this).apply {
                    setImageBitmap(bmp)
                    adjustViewBounds = true
                }, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
        }
    }

    private fun chosen(): List<Note> =
        checks.filter { it.first.isChecked }.map { it.second }

    private fun shareSelected() {
        val notes = chosen()
        if (notes.isEmpty()) {
            Toast.makeText(this, "Tick at least one page", Toast.LENGTH_SHORT).show()
            return
        }
        val uris = ArrayList<Uri>()
        for (n in notes) {
            val src = NotesStore.imageFile(this, n.image)
            val v = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, n.image)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/StudyNotes")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: continue
            contentResolver.openOutputStream(uri)?.use { out ->
                src.inputStream().use { it.copyTo(out) }
            }
            v.clear()
            v.put(MediaStore.Images.Media.IS_PENDING, 0)
            contentResolver.update(uri, v, null, null)
            uris.add(uri)
        }
        if (uris.isEmpty()) return

        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_TEXT, prompt)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val cd = ClipData.newRawUri("", uris[0])
            uris.drop(1).forEach { cd.addItem(ClipData.Item(it)) }
            clipData = cd
        }
        startActivity(Intent.createChooser(intent, "Send to Claude"))
    }

    private fun deleteSelected() {
        val gone = chosen()
        if (gone.isEmpty()) return
        val keep = NotesStore.load(this).filter { n -> gone.none { it.time == n.time } }
        gone.forEach { NotesStore.imageFile(this, it.image).delete() }
        val arr = JSONArray()
        keep.forEach {
            arr.put(JSONObject().put("time", it.time).put("image", it.image).put("text", it.text))
        }
        File(filesDir, "notes/index.json").writeText(arr.toString())
        render()
    }
}
