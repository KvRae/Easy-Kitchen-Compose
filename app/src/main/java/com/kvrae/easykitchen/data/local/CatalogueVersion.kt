package com.kvrae.easykitchen.data.local

import java.io.File
import java.io.IOException

/** Which version of the server's recipes is saved on the phone. */
interface CatalogueVersion {
    fun read(): String?

    /** Null forgets the version, so that the next request downloads everything. */
    fun save(version: String?)
}

/**
 * Kept with the [appVersion] that saved the recipes: a newer app may read more of each recipe,
 * so it must download them once even when they haven't changed on the server.
 */
class CatalogueVersionFile(private val file: File, private val appVersion: Int) : CatalogueVersion {

    override fun read(): String? = try {
        file.takeIf { it.exists() }?.readLines()
            ?.takeIf { it.size == 2 && it[0] == appVersion.toString() }?.get(1)
    } catch (_: IOException) {
        null
    }

    override fun save(version: String?) {
        file.delete()
        if (version == null) return
        try {
            file.writeText("$appVersion\n$version")
        } catch (_: IOException) {
            // Without a version the recipes are only downloaded once more
            file.delete()
        }
    }
}
