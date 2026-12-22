package com.dshatz.nextnote.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.dshatz.nextnote.db.NextNoteDatabase

public fun iosDatabaseDriver(): SqlDriver = NativeSqliteDriver(NextNoteDatabase.Schema, "nextnote.db")
