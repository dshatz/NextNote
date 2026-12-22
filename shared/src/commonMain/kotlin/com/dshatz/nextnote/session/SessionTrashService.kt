package com.dshatz.nextnote.session

import com.dshatz.nextcloud.trash.TrashItem
import com.dshatz.nextcloud.trash.TrashService
import org.koin.core.annotation.Single

@Single
internal class SessionTrashService(private val session: SessionManager) : TrashService {
    override suspend fun list(): List<TrashItem> = session.trash.list()
    override suspend fun download(item: TrashItem): ByteArray = session.trash.download(item)
    override suspend fun restore(item: TrashItem) = session.trash.restore(item)
    override suspend fun delete(item: TrashItem) = session.trash.delete(item)
    override suspend fun empty() = session.trash.empty()
}
