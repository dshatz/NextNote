package com.dshatz.nextnote.di

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.dshatz.nextnote.db.NextNoteDatabase

public fun androidDatabaseDriver(context: Context): SqlDriver =
    AndroidSqliteDriver(NextNoteDatabase.Schema, context, DATABASE_NAME)

private const val DATABASE_NAME = "nextnote.db"
