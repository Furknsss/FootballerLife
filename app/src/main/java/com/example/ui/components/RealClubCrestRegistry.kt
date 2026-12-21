package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.SquadMemberInfo
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** Names are only used when unambiguous. Never match a foreign club by a shared abbreviation. */
object RealClubCrestRegistry {
    private var clubs: Map<String,String> = emptyMap()
    private var names: Map<String,String> = emptyMap()
    private var players: Map<String,String> = emptyMap()
    private val requests = Semaphore(3)
    private val cache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun install(logos: Map<String,String>, byName: Map<String,String>, portraits: Map<String,String>) {
        clubs = logos
        names = byName
        players = portraits
    }

    private fun download(context: Context, filename: String): Bitmap? {
        val dir = File(context.cacheDir, "football-portraits").apply { mkdirs() }
        val file = File(dir,filename)
        if (file.exists()) BitmapFactory.decodeFile(file.path)?.let { return it }
        val conn = URL("https://img.a.transfermarkt.technology/portrait/big/$filename").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 5000
            conn.readTimeout = 8000
            if (conn.responseCode != 200 || conn.contentLength > 1_000_000) return null
            val tmp = File.createTempFile("img", ".part", dir)
            try {
                conn.inputStream.use { input ->
                    tmp.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var length = 0
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            length += read
                            if (length > 1_000_000) return null
                            output.write(buffer,0,read)
                        }
                    }
                }
                val bitmap = BitmapFactory.decodeFile(tmp.path) ?: return null
                tmp.renameTo(file)
                return bitmap
            } finally { tmp.delete() }
        } finally { conn.disconnect() }
    }

    @Composable
    private fun render(path: String, label: String, modifier: Modifier, photo: Boolean): Boolean = key(path) {
        val context = LocalContext.current.applicationContext
        val bitmap by produceState(cache.get(path),path) {
            if (value == null) value = withContext(Dispatchers.IO) {
                try {
                    val image = if (photo) requests.withPermit {
                        cache.get(path) ?: download(context,path)
                    } else context.assets.open("football/clubs/$path.webp").use {
                        BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply { inSampleSize = 2 })
                    }
                    image?.also { cache.put(path,it) }
                } catch (_: IOException) { null }
            }
        }
        val loaded = bitmap
        if (loaded != null) Image(loaded.asImageBitmap(), label, modifier,
            contentScale = if (photo) ContentScale.Crop else ContentScale.Fit)
        loaded != null
    }

    @Composable
    fun crest(id: String?, name: String?, modifier: Modifier): Boolean {
        val path = clubs[id ?: names[name] ?: return false] ?: return false
        return render(path,name.orEmpty(),modifier,false)
    }

    @Composable
    fun portrait(id: String?, label: String, modifier: Modifier): Boolean {
        val path = players[id] ?: return false
        return render(path,label,modifier,true)
    }
}

@Composable
fun SquadPortrait(member: SquadMemberInfo) {
    val modifier = Modifier.size(38.dp).clip(CircleShape)
    if (!RealClubCrestRegistry.portrait(member.id, member.name, modifier)) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Text(member.name.take(1),color=MaterialTheme.colorScheme.primary)
        }
    }
}
