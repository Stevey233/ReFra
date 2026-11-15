package com.dot.gallery.feature_node.presentation.search

import java.io.File
import java.io.IOException

/**
 * Tags read from `tags.tsv` files in album folders and their parent folders.
 *
 * Each line of a `tags.tsv` is `relative/path<TAB>space separated tags`, with the
 * path relative to the folder that holds the file. Reading these files needs All
 * Files Access; without it the files can't be read and no media has tags.
 */
class TagIndex {

    private class Parsed(val lastModified: Long, val tags: Map<String, String>)

    private var dirsKey = -1
    private var tagFiles: List<File> = emptyList()
    private val parsed = HashMap<String, Parsed>()
    private var index: Map<String, String> = emptyMap()

    /**
     * Returns the media whose file name or tags contain every space-separated term
     * of [query], ignoring case. Re-reads a `tags.tsv` only when its mtime changes.
     */
    @Synchronized
    fun <T> match(query: String, media: List<T>, path: (T) -> String, name: (T) -> String): List<T> {
        val terms = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (terms.isEmpty()) return emptyList()
        refresh(media, path)
        if (index.isEmpty()) return emptyList()
        return media.filter { item ->
            val tags = index[path(item)] ?: return@filter false
            val fileName = name(item).lowercase()
            terms.all { fileName.contains(it) || tags.contains(it) }
        }
    }

    private fun <T> refresh(media: List<T>, path: (T) -> String) {
        if (media.size != dirsKey) {
            val found = LinkedHashSet<File>()
            val seen = HashSet<String>()
            for (dir in media.mapNotNullTo(HashSet()) { File(path(it)).parent }) {
                var d: File? = File(dir)
                while (d != null && seen.add(d.path)) {
                    val f = File(d, FILE_NAME)
                    if (f.isFile) found.add(f)
                    d = d.parentFile
                }
            }
            tagFiles = found.toList()
            dirsKey = media.size
        }
        var changed = parsed.keys.retainAll(tagFiles.mapTo(HashSet()) { it.path })
        for (f in tagFiles) {
            val mtime = f.lastModified()
            if (parsed[f.path]?.lastModified == mtime) continue
            val tags = HashMap<String, String>()
            try {
                f.forEachLine { line ->
                    val tab = line.indexOf('\t')
                    if (tab > 0) {
                        tags[File(f.parentFile, line.substring(0, tab)).path] =
                            line.substring(tab + 1).lowercase()
                    }
                }
            } catch (e: IOException) {
                // Unreadable now; the next search tries again.
                continue
            }
            parsed[f.path] = Parsed(mtime, tags)
            changed = true
        }
        if (changed) {
            index = HashMap<String, String>().apply { parsed.values.forEach { putAll(it.tags) } }
        }
    }

    private companion object {
        const val FILE_NAME = "tags.tsv"
    }
}
