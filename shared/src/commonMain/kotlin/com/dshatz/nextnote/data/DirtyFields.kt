package com.dshatz.nextnote.data

internal object DirtyFields {
    const val TITLE = 1L
    const val CONTENT = 2L
    const val FAVORITE = 4L
    const val ALL = TITLE or CONTENT or FAVORITE
}
