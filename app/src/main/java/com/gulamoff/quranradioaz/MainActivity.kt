package com.gulamoff.quranradioaz

import android.content.Context
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private lateinit var tvCurrentTitle: TextView
    private lateinit var btnPlayPause: Button
    private lateinit var ivLogo: ImageView
    private lateinit var lvSurahs: ListView

    private val repoBase = "https://raw." + "githubusercontent." + "com/gulamoff042/quran-stream/main"
    private val surahTitles = mutableListOf<String>()
    private val surahUrls = mutableListOf<String>()
    private var currentIndex = 0
    private var isPrepared = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvCurrentTitle = findViewById(R.id.tvCurrentTitle)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        ivLogo = findViewById(R.id.ivLogo)
        lvSurahs = findViewById(R.id.lvSurahs)

        ivLogo.setImageResource(R.drawable.logo)

        val prefs = getSharedPreferences("quran_prefs", Context.MODE_PRIVATE)
        currentIndex = prefs.getInt("last_index", 0)

        btnPlayPause.setOnClickListener {
            val mp = mediaPlayer
            if (mp != null && isPrepared) {
                if (mp.isPlaying) {
                    mp.pause()
                    btnPlayPause.text = "▶ Oxut"
                } else {
                    mp.start()
                    btnPlayPause.text = "⏸ Pauza"
                }
            } else if (surahUrls.isNotEmpty()) {
                playSurah(currentIndex, true)
            }
        }

        findViewById<Button>(R.id.btnPrev).setOnClickListener {
            if (currentIndex > 0) playSurah(currentIndex - 1, true)
        }

        findViewById<Button>(R.id.btnNext).setOnClickListener {
            if (currentIndex + 1 < surahUrls.size) playSurah(currentIndex + 1, true)
        }

        lvSurahs.setOnItemClickListener { _, _, position, _ ->
            playSurah(position, true)
        }

        loadPlaylist()
    }

    private fun loadPlaylist() {
        thread {
            try {
                val lines = URL("$repoBase/playlist.m3u").readText(Charsets.UTF_8).lines()
                var currentName = ""
                for (line in lines) {
                    val trimmed = line.trim()
                    if (trimmed.startsWith("#EXTINF")) {
                        currentName = trimmed.substringAfterLast(",").trim()
                    } else if (trimmed.startsWith("http")) {
                        surahTitles.add(currentName)
                        surahUrls.add(trimmed)
                    }
                }
                runOnUiThread {
                    val adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, surahTitles) {
                        override fun getView(pos: Int, convertView: android.view.View?, parent: android.view.ViewGroup): android.view.View {
                            val v = super.getView(pos, convertView, parent) as TextView
                            v.setTextColor(0xFFFFFFFF.toInt())
                            v.textSize = 16f
                            return v
                        }
                    }
                    lvSurahs.adapter = adapter
                    if (currentIndex !in surahUrls.indices) currentIndex = 0
                    if (surahTitles.isNotEmpty()) {
                        tvCurrentTitle.text = surahTitles[currentIndex]
                        playSurah(currentIndex, false)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { tvCurrentTitle.text = "İnternet xətası" }
            }
        }
    }

    private fun playSurah(index: Int, autoStart: Boolean) {
        if (index !in surahUrls.indices) return
        currentIndex = index
        isPrepared = false
        getSharedPreferences("quran_prefs", Context.MODE_PRIVATE).edit().putInt("last_index", index).apply()

        tvCurrentTitle.text = "${surahTitles[index]} (Yüklənir...)"
        btnPlayPause.text = "▶ Oxut"

        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setDataSource(surahUrls[index])
            setOnPreparedListener { mp ->
                isPrepared = true
                tvCurrentTitle.text = surahTitles[index]
                if (autoStart) {
                    mp.start()
                    btnPlayPause.text = "⏸ Pauza"
                }
            }
            setOnCompletionListener {
                if (currentIndex + 1 < surahUrls.size) {
                    playSurah(currentIndex + 1, true)
                } else {
                    btnPlayPause.text = "▶ Oxut"
                }
            }
            setOnErrorListener { _, _, _ ->
                tvCurrentTitle.text = "Xəta: ${surahTitles[index]}"
                true
            }
            prepareAsync()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
