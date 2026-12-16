package com.flipanddown.app.data

import dagger.*
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@dagger.Module
@InstallIn(SingletonComponent::class)
abstract class Bindings {
    @Binds abstract fun settings(store: PreferencesStore): SettingsRepository

    @Binds abstract fun sessions(store: LocalSessions): SessionRepository
}
