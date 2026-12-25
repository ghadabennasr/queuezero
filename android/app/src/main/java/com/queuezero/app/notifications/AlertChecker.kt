package com.queuezero.app.notifications

import com.queuezero.app.data.AppResult
import com.queuezero.app.data.remote.NotificationDto
import com.queuezero.app.data.repository.AlertRepository

/** Asks the server for alerts that fired and shows each of them once. */
class AlertChecker(
    private val repository: AlertRepository,
    private val canShow: () -> Boolean,
    private val show: (NotificationDto) -> Unit
) {

    suspend fun check() {
        // Leave them unread while they can't be shown, so none is lost.
        if (!canShow()) return
        val unread = (repository.unreadNotifications() as? AppResult.Success)?.value ?: return
        unread.forEach {
            show(it)
            repository.markRead(it.id)
        }
    }
}
