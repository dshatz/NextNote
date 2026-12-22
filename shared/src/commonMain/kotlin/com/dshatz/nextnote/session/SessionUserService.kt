package com.dshatz.nextnote.session

import com.dshatz.nextcloud.user.UserProfile
import com.dshatz.nextcloud.user.UserService
import org.koin.core.annotation.Single

@Single
internal class SessionUserService(private val session: SessionManager) : UserService {
    override suspend fun current(): UserProfile = session.user.current()
    override suspend fun avatar(userId: String, size: Int): ByteArray = session.user.avatar(userId, size)
}
