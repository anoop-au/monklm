package com.example.litertsm8850

import android.app.Application
import com.example.litertsm8850.data.AppSettings
import com.example.litertsm8850.data.ChatHistoryStore
import com.example.litertsm8850.data.ModelRepository
import com.example.litertsm8850.data.NotesStore
import timber.log.Timber

class LiteRtApp : Application() {
    lateinit var modelRepository: ModelRepository
        private set
    lateinit var appSettings: AppSettings
        private set
    lateinit var chatHistoryStore: ChatHistoryStore
        private set
    lateinit var notesStore: NotesStore
        private set

    override fun onCreate() {
        super.onCreate()
        appSettings = AppSettings(this)
        modelRepository = ModelRepository(contentResolver, filesDir).also {
            it.setHfToken(appSettings.hfToken)
        }
        chatHistoryStore = ChatHistoryStore(this)
        notesStore = NotesStore(this)
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        Timber.i(
            "MonkLM: application start, device=%s %s",
            android.os.Build.MODEL,
            android.os.Build.SOC_MODEL
        )
    }

    companion object {
        fun from(app: Application): LiteRtApp = app as LiteRtApp
    }
}
