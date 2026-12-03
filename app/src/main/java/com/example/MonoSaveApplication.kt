package com.example

import android.app.Application
import com.example.data.backup.BackupExportManager
import com.example.data.local.MonoSaveDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.MonoSaveRepository
import com.example.domain.security.VaultCryptoManager

class MonoSaveApplication : Application() {
    val database by lazy { MonoSaveDatabase.getInstance(this) }
    val preferencesManager by lazy { PreferencesManager(this) }
    val vaultCryptoManager by lazy { VaultCryptoManager() }
    val repository by lazy {
        MonoSaveRepository(
            context = this,
            dao = database.monoSaveDao(),
            preferencesManager = preferencesManager,
            vaultCryptoManager = vaultCryptoManager,
        )
    }
    val backupExportManager by lazy {
        BackupExportManager(
            context = this,
            dao = database.monoSaveDao(),
        )
    }
}
