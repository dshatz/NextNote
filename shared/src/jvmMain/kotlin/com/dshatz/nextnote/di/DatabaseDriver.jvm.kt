package com.dshatz.nextnote.di

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dshatz.nextnote.db.NextNoteDatabase
import java.io.File

/** Opens (and creates or migrates) the database in [file]; pass null for an in-memory database. */
public fun jvmDatabaseDriver(file: File?): SqlDriver {
    file?.parentFile?.mkdirs()
    val driver = JdbcSqliteDriver(if (file == null) JdbcSqliteDriver.IN_MEMORY else "jdbc:sqlite:${file.path}")
    val version = driver.executeQuery(null, "PRAGMA user_version", { cursor ->
        QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
    }, 0).value
    val target = NextNoteDatabase.Schema.version
    if (version == 0L) {
        NextNoteDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA user_version = $target", 0)
    } else if (version < target) {
        NextNoteDatabase.Schema.migrate(driver, version, target)
        driver.execute(null, "PRAGMA user_version = $target", 0)
    }
    return driver
}
