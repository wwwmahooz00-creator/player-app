package com.seedha.player

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class MainActivity : AppCompatActivity() {
    private var player: ExoPlayer? = null
    private lateinit var view: PlayerView
    private lateinit var status: TextView
    private lateinit var urlBox: EditText

    private val pickFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            play(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        view = findViewById(R.id.player)
        status = findViewById(R.id.status)
        urlBox = findViewById(R.id.url)

        findViewById<Button>(R.id.paste).setOnClickListener {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val text = cm.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
            if (text.isNotEmpty()) { urlBox.setText(text); play(Uri.parse(text)) }
        }
        findViewById<Button>(R.id.play).setOnClickListener {
            val text = urlBox.text.toString().trim()
            if (text.isNotEmpty()) play(Uri.parse(text))
        }
        findViewById<Button>(R.id.file).setOnClickListener { pickFile.launch(arrayOf("video/*")) }
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: Intent?) {
        val uri: Uri? = when (i?.action) {
            Intent.ACTION_VIEW -> i.data
            Intent.ACTION_SEND -> i.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.let { Uri.parse(it) }
            else -> null
        }
        if (uri != null) { urlBox.setText(uri.toString()); play(uri) }
    }

    private fun play(uri: Uri) {
        player?.release()
        val p = ExoPlayer.Builder(this).build()
        p.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                status.text = "Ye link chal nahi saka. Link seedha video file (mp4, m3u8, webm) ka hona chahiye, " +
                    "kisi website ka page nahi. (${error.errorCodeName})"
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) status.text = "Chal raha hai"
                if (state == Player.STATE_BUFFERING) status.text = "Load ho raha hai..."
            }
        })
        view.player = p
        p.setMediaItem(MediaItem.fromUri(uri))
        p.prepare()
        p.playWhenReady = true
        player = p
    }

    override fun onStop() { super.onStop(); player?.pause() }
    override fun onDestroy() { super.onDestroy(); player?.release(); player = null }
}
