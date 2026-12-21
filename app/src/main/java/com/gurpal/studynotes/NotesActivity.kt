package com.gurpal.studynotes

import android.app.Activity
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotesActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        val notes = NotesStore.load(this).reversed()   // newest first

        if (notes.isEmpty()) {
            list.addView(TextView(this).apply { text = "No notes yet. Capture something first." })
        }
        notes.forEach { n ->
            list.addView(TextView(this).apply {
                text = fmt.format(Date(n.time))
                textSize = 16f
                setPadding(0, pad, 0, pad / 2)
            })
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bmp = BitmapFactory.decodeFile(NotesStore.imageFile(this, n.image).path, opts)
            if (bmp != null) {
                list.addView(ImageView(this).apply {
                    setImageBitmap(bmp)
                    adjustViewBounds = true
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                })
            }
            list.addView(TextView(this).apply {
                text = n.text
                setTextIsSelectable(true)
                setPadding(0, pad / 2, 0, pad)
            })
        }
        setContentView(ScrollView(this).apply { addView(list) })
    }
}
