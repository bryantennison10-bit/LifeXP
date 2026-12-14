package com.example.lifexp.data

import com.example.lifexp.data.local.JournalEntryEntity
import com.example.lifexp.data.local.LifeXPDatabase
import com.example.lifexp.data.model.XpMath
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class JournalRepository(db: LifeXPDatabase) {
    private val dao = db.journalDao()
    private val statsDao = db.statsDao()

    fun observeByDay(epochDay: Long) = dao.observeByDay(epochDay)
    fun observeAll() = dao.observeAll()

    /**
     * The first entry written for a day earns XP; editing it later does not.
     * Photos that were removed from the entry are deleted from storage.
     */
    suspend fun save(entry: JournalEntryEntity) {
        val previous = dao.observeByDay(entry.epochDay).first()
        dao.upsert(entry)
        if (previous == null) statsDao.addXp(XpMath.JOURNAL_XP)

        if (previous != null) {
            val kept = paths(entry.photoUris).toSet()
            val removed = paths(previous.photoUris).filter { it !in kept }
            if (removed.isNotEmpty()) {
                withContext(Dispatchers.IO) { removed.forEach { runCatching { File(it).delete() } } }
            }
        }
    }

    /**
     * Deletes photo files in [dir] that no entry refers to (for example photos picked
     * and then never saved). Files younger than an hour are kept, in case they belong
     * to an entry that is still being written.
     */
    suspend fun deleteOrphanPhotos(dir: File) = withContext(Dispatchers.IO) {
        if (!dir.isDirectory) return@withContext
        val used = dao.observeAll().first().flatMap { paths(it.photoUris) }.toSet()
        val cutoff = System.currentTimeMillis() - 60 * 60 * 1000L
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.absolutePath !in used && file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }

    private fun paths(raw: String): List<String> =
        raw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
}
