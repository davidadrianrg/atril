package com.davidadrianrg.atril.data.sync

import android.content.Context
import com.davidadrianrg.atril.core.sync.cloud.DriveSavesBackend
import com.davidadrianrg.atril.core.sync.cloud.SaveCloud
import com.davidadrianrg.atril.core.sync.webdav.WebDavClient
import com.davidadrianrg.atril.data.local.SettingsDataStore
import com.google.android.gms.auth.GoogleAuthUtil

/**
 * Crea el backend de saves de juegos locales según el ajuste del usuario:
 * **WebDAV** (URL/usuario/clave) o **Google Drive** (cuenta conectada, API
 * REST con token fresco por llamada vía GoogleAuthUtil).
 */
object SaveCloudFactory {

    const val PROVIDER_WEBDAV = "webdav"
    const val PROVIDER_DRIVE = "drive"

    fun create(context: Context, settings: SettingsDataStore): SaveCloud? {
        return when (settings.getSaveCloudProviderBlocking()) {
            PROVIDER_DRIVE -> {
                val account = settings.getDriveAccountBlocking()
                if (account.isBlank()) return null
                DriveSavesBackend(
                    tokenProvider = {
                        kotlinx.coroutines.runBlocking {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                GoogleAuthUtil.getToken(
                                    context.applicationContext,
                                    android.accounts.Account(account, "com.google"),
                                    "oauth2:https://www.googleapis.com/auth/drive.file",
                                )
                            }
                        }
                    },
                )
            }
            else -> {
                val url = settings.getWebDavUrlBlocking()
                if (url.isBlank()) return null
                WebDavClient(
                    baseUrl = url,
                    username = settings.getWebDavUserBlocking(),
                    password = settings.getWebDavPassBlocking(),
                )
            }
        }
    }
}
