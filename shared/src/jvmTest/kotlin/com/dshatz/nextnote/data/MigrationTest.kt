package com.dshatz.nextnote.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dshatz.nextnote.db.NextNoteDatabase
import com.dshatz.nextnote.di.jvmDatabaseDriver
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MigrationTest {
    private val file = File.createTempFile("nextnote", ".db").also { it.delete() }

    @AfterTest
    fun cleanUp() {
        file.delete()
    }

    @Test
    fun version1DatabaseGetsEmptyCategoriesAndRefetchesEverything() {
        JdbcSqliteDriver("jdbc:sqlite:${file.path}").use { v1 ->
            v1.execute(null, "CREATE TABLE sync_meta (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL)", 0)
            v1.execute(
                null,
                """
                CREATE TABLE note (
                    local_id TEXT NOT NULL PRIMARY KEY, remote_id INTEGER UNIQUE, etag TEXT,
                    title TEXT NOT NULL, content TEXT NOT NULL,
                    favorite INTEGER NOT NULL DEFAULT 0, read_only INTEGER NOT NULL DEFAULT 0,
                    modified INTEGER NOT NULL, dirty_fields INTEGER NOT NULL DEFAULT 0,
                    rev INTEGER NOT NULL DEFAULT 0, deleted INTEGER NOT NULL DEFAULT 0, sync_error TEXT
                )
                """.trimIndent(),
                0,
            )
            v1.execute(null, "INSERT INTO note(local_id, remote_id, title, content, modified) VALUES ('a', 1, 'T', 'B', 1)", 0)
            v1.execute(null, "INSERT INTO sync_meta VALUES ('pruneBefore', '123'), ('account', 'x')", 0)
            v1.execute(null, "PRAGMA user_version = 1", 0)
        }

        val driver = jvmDatabaseDriver(file)
        val database = NextNoteDatabase(driver)

        assertEquals("", database.noteQueries.selectByLocalId("a").executeAsOne().category)
        assertNull(database.syncMetaQueries.selectValue("pruneBefore").executeAsOneOrNull())
        assertEquals("x", database.syncMetaQueries.selectValue("account").executeAsOne())
        val version = driver.executeQuery(null, "PRAGMA user_version", { c ->
            QueryResult.Value(if (c.next().value) c.getLong(0) else null)
        }, 0).value
        assertEquals(NextNoteDatabase.Schema.version, version)
        driver.close()
    }
}
