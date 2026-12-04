package com.papercliff.app.ui.onboarding

import android.content.res.Resources
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.papercliff.app.R
import com.papercliff.app.ui.components.errorToasts
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class PermRow(val key: String, val title: String, val why: String, val granted: Boolean, val button: String)
data class PermsUi(val required: List<PermRow>, val optional: List<PermRow>, val footer: String, val canContinue: Boolean)

const val PERM_PHOTOS = "photos"
const val PERM_WALLPAPER = "wallpaper"
const val PERM_NOTIFICATIONS = "notifications"

class OnboardingViewModel(private val res: Resources, private val markDone: suspend () -> Unit = {}) : ViewModel() {
    private val _perms = MutableStateFlow(build(false, false, false))
    val perms: StateFlow<PermsUi> = _perms
    private val _toasts = Channel<String>(Channel.BUFFERED)
    val toasts: Flow<String> = _toasts.receiveAsFlow()
    private val errors = errorToasts(_toasts, res)

    fun refresh(photosGranted: Boolean, wallpaperActive: Boolean, notificationsGranted: Boolean) {
        _perms.value = build(photosGranted, wallpaperActive, notificationsGranted)
    }

    /** Guarda `onboardingDone` y, solo después, ejecuta [then] (la navegación). */
    fun finish(then: () -> Unit) {
        viewModelScope.launch(errors) { markDone(); then() }
    }

    private fun build(photos: Boolean, wallpaper: Boolean, notifications: Boolean): PermsUi {
        fun row(key: String, title: Int, why: Int, granted: Boolean, button: Int) =
            PermRow(key, res.getString(title), res.getString(why), granted, res.getString(if (granted) R.string.perm_done else button))
        val required = listOf(
            row(PERM_PHOTOS, R.string.perm_photos_title, R.string.perm_photos_why, photos, R.string.perm_allow),
            row(PERM_WALLPAPER, R.string.perm_wallpaper_title, R.string.perm_wallpaper_why, wallpaper, R.string.perm_activate),
        )
        val optional = listOf(row(PERM_NOTIFICATIONS, R.string.perm_notifications_title, R.string.perm_notifications_why, notifications, R.string.perm_allow))
        val missing = required.count { !it.granted }
        val footer = when (missing) {
            0 -> res.getString(R.string.perms_all_ready)
            1 -> res.getString(R.string.perms_missing_one)
            else -> res.getString(R.string.perms_missing_many, missing)
        }
        return PermsUi(required, optional, footer, canContinue = missing == 0)
    }
}
