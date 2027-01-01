package com.gulamoff.quranradioaz

import android.content.Context
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.load
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {
    private lateinit var player: ExoPlayer
    private lateinit var tvCurrentTitle: TextView
    private lateinit var btnPlayPause: Button
    private lateinit var ivLogo: ImageView
    private lateinit var lvSurahs: ListView
    private val repoBase = "https://raw." + "githubusercontent." + "com/gulamoff042/quran-stream/main"
    private val surahTitles = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        tvCurrentTitle = findViewById(R.id.tvCurrentTitle)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        ivLogo = findViewById(R.id.ivLogo)
        lvSurahs = findViewById(R.id.lvSurahs)

        ivLogo.load("$repoBase/logo.jpg")
        player = ExoPlayer.Builder(this).build()
        val prefs = getSharedPreferences("quran_prefs", Context.MODE_PRIVATE)

        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = player.currentMediaItemIndex
                if (idx in surahTitles.indices) {
                    tvCurrentTitle.text = surahTitles[idx]
                    prefs.edit().putInt("last_index", idx).apply()
                }
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                btnPlayPause.text = if (isPlaying) "⏸ Pauza" else "▶ Oxut"
            }
        })

        btnPlayPause.setOnClickListener { if (player.isPlaying) player.pause() else player.play() }
        findViewById<Button>(R.id.btnPrev).setOnClickListener { if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem() }
        findViewById<Button>(R.id.btnNext).setOnClickListener { if (player.hasNextMediaItem()) player.seekToNextMediaItem() }
        lvSurahs.setOnItemClickListener { _, _, position, _ -> player.seekTo(position, 0L); player.play() }

        loadPlaylist(prefs.getInt("last_index", 0))
    }

    private fun loadPlaylist(savedIndex: Int) {
        thread {
            try {
                val lines = URL("$repoBase/playlist.m3u").readText(Charsets.UTF_8).lines()
                val items = mutableListOf<MediaItem>()
                var currentName = ""
                for (line in lines) {
                    val trimmed = line.trim()
                    if (trimmed.startsWith("#EXTINF")) currentName = trimmed.substringAfterLast(",").trim()
                    else if (trimmed.startsWith("http")) {
                        surahTitles.add(currentName)
                        items.add(MediaItem.fromUri(trimmed))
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
                    player.setMediaItems(items)
                    val startIdx = if (savedIndex in items.indices) savedIndex else 0
                    player.seekTo(startIdx, 0L)
                    player.prepare()
                    if (surahTitles.isNotEmpty()) tvCurrentTitle.text = surahTitles[startIdx]
                }
            } catch (e: Exception) {
                runOnUiThread { tvCurrentTitle.text = "İnternet xətası" }
            }
        }
    }

    override fun onDestroy() { super.onDestroy(); player.release() }
}
