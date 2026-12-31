package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListViewModel

internal val AlertListViewModel.notice: ActionNotice? get() = actions.value.notice

internal inline fun <reified T : ActionNotice> AlertListViewModel.noticeOf(): T = checkNotNull(notice as? T)
