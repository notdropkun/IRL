package com.irl.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import com.irl.app.platform.MessageEvent
import com.irl.app.platform.NotificationPicture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

internal enum class CreatorReaction(val label: String, val events: Set<MessageEvent>) {
    RETURN("Side-eye or suspicious", setOf(MessageEvent.APP_RETURN, MessageEvent.APP_USAGE)),
    SCROLL("Confused or deadpan", setOf(MessageEvent.SCREEN, MessageEvent.EXTENDED)),
    WAIT("Waiting or impatient", setOf(MessageEvent.TASK_CREATED, MessageEvent.ELAPSED, MessageEvent.FOLLOW_UP)),
    COMPLETE("Celebration", setOf(MessageEvent.TASK_COMPLETED)),
    VICTORY("Ironic victory", setOf(MessageEvent.ACHIEVEMENT, MessageEvent.WEEKLY)),
}

internal object CreatorMemePack {
    private const val MAX_IMAGE_BYTES = 6 * 1024 * 1024
    private const val MAX_IMPORT_BYTES = 48 * 1024 * 1024
    private const val MAX_FILES = 100
    private const val MAX_ENTRIES = 240
    private val formats = setOf("image/jpeg", "image/png", "image/webp")
    private val extension = Regex(".*\\.(jpg|jpeg|png|webp)$", RegexOption.IGNORE_CASE)
    private val memeName = Regex("([A-Z]+)-([a-f0-9]{64})\\.jpg")
    private val importLock = Mutex()

    data class Result(val added: Int, val skipped: Int, val total: Int, val partial: Boolean)

    private fun directory(context: Context) = File(context.filesDir, "irl_creator_meme_pack")
    private fun files(context: Context) = directory(context).listFiles().orEmpty()
        .filter { it.isFile && memeName.matches(it.name) }

    suspend fun count(context: Context): Int = withContext(Dispatchers.IO) { files(context).size }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        importLock.withLock {
            directory(context).listFiles().orEmpty()
                .filter { it.isFile && (memeName.matches(it.name) || it.name.startsWith("meme-") && it.extension == "tmp") }
                .forEach { it.delete() }
        }
    }

    fun picture(context: Context, event: MessageEvent, index: Int, recent: Set<String>): NotificationPicture? {
        val candidates = files(context).filter { file ->
            CreatorReaction.entries.any { file.name.startsWith("${it.name}-") && event in it.events }
        }.sortedBy { it.name }
        if (candidates.isEmpty()) return null
        val start = Math.floorMod(index, candidates.size)
        return (candidates.drop(start) + candidates.take(start)).firstNotNullOfOrNull { file ->
            val id = "creator-${file.nameWithoutExtension}"
            if (id in recent) null else BitmapFactory.decodeFile(file.path)?.let { NotificationPicture(id, it) }
        }
    }

    suspend fun importCollection(context: Context, uri: Uri, reaction: CreatorReaction, tree: Boolean): Result =
        withContext(Dispatchers.IO) {
            importLock.withLock {
                val target = directory(context)
                if (!target.isDirectory && !target.mkdirs()) throw IOException("Cannot create the local image store")
                val existing = files(context).mapTo(mutableSetOf()) { it.nameWithoutExtension.substringAfter('-') }
                val importer = Import(target, reaction, existing)
                val partial = try {
                    if (tree) readTree(context, uri, importer) else readZip(context, uri, importer)
                    false
                } catch (_: ImportLimit) {
                    true
                }
                Result(importer.added, importer.skipped, existing.size, partial)
            }
        }

    private fun readZip(context: Context, uri: Uri, importer: Import) {
        val source = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open ZIP")
        source.buffered().use { input ->
            input.mark(4)
            val signature = ByteArray(4).also { DataInputStream(input).readFully(it) }
            if (!signature.contentEquals(byteArrayOf(0x50, 0x4b, 3, 4))) throw IOException("Invalid or empty ZIP")
            input.reset()
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    importer.visit()
                    val name = entry.name.trimEnd('/')
                    if (entry.size > MAX_IMAGE_BYTES) throw ImportLimit()
                    if (entry.isDirectory || !isSafeZipPath(name) || !extension.matches(name)) {
                        importer.discard(zip)
                    } else {
                        importer.image(zip)
                    }
                    zip.closeEntry()
                }
            }
        }
    }

    private fun readTree(context: Context, uri: Uri, importer: Import) {
        val resolver = context.contentResolver
        val folders = ArrayDeque<String>().apply { add(DocumentsContract.getTreeDocumentId(uri)) }
        val visited = mutableSetOf<String>()
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE)
        while (folders.isNotEmpty()) {
            val folder = folders.removeFirst()
            if (!visited.add(folder)) continue
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(uri, folder)
            val cursor = resolver.query(children, projection, null, null, null) ?: throw IOException("Cannot open folder")
            cursor.use {
                while (cursor.moveToNext()) {
                    importer.visit()
                    val id = cursor.getString(0)
                    if (cursor.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) {
                        folders.addLast(id)
                    } else if (extension.matches(cursor.getString(1).orEmpty())) {
                        val document = DocumentsContract.buildDocumentUriUsingTree(uri, id)
                        try {
                            resolver.openInputStream(document)?.use(importer::image) ?: importer.skip()
                        } catch (_: IOException) {
                            importer.skip()
                        }
                    }
                }
            }
        }
    }

    internal fun isSafeZipPath(name: String): Boolean =
        name.isNotBlank() && name.length <= 240 && '\\' !in name && ':' !in name &&
            name.none { it.code < 32 } && name.split('/').none { it.isBlank() || it == "." || it == ".." }

    private class Import(private val target: File, private val reaction: CreatorReaction, private val hashes: MutableSet<String>) {
        var added = 0
            private set
        var skipped = 0
            private set
        private var entries = 0
        private var bytes = 0

        fun visit() {
            if (++entries > MAX_ENTRIES || hashes.size >= MAX_FILES) throw ImportLimit()
        }

        fun skip() { skipped++ }
        fun discard(input: InputStream) {
            read(input, null)
            skip()
        }

        fun image(input: InputStream) {
            val raw = ByteArrayOutputStream()
            read(input, raw)
            val normalized = normalize(raw.toByteArray()) ?: return skip()
            val hash = MessageDigest.getInstance("SHA-256").digest(normalized).joinToString("") { "%02x".format(it) }
            if (hash in hashes) return skip()
            val path = File(target, "${reaction.name}-$hash.jpg")
            val staged = File.createTempFile("meme-", ".tmp", target)
            try {
                staged.writeBytes(normalized)
                if (!staged.renameTo(path)) throw IOException("Cannot save imported image")
                hashes.add(hash)
                added++
            } finally {
                staged.delete()
            }
        }

        private fun read(input: InputStream, output: ByteArrayOutputStream?) {
            val buffer = ByteArray(16 * 1024)
            var imageBytes = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) return
                imageBytes += count
                bytes += count
                if (imageBytes > MAX_IMAGE_BYTES || bytes > MAX_IMPORT_BYTES) throw ImportLimit()
                output?.write(buffer, 0, count)
            }
        }
    }

    private fun normalize(bytes: ByteArray): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (bounds.outMimeType !in formats || width !in 32..8192 || height !in 32..8192 || width.toLong() * height > 16_000_000) return null
        var sample = 1
        while (maxOf(width, height) / sample > 1024) sample *= 2
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        return try {
            ByteArrayOutputStream().use { output ->
                if (bitmap.compress(Bitmap.CompressFormat.JPEG, 88, output)) output.toByteArray() else null
            }
        } finally {
            bitmap.recycle()
        }
    }

    private class ImportLimit : RuntimeException()
}
