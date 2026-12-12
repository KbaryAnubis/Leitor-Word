package com.example

import android.app.Application
import android.content.Context
import com.example.data.db.LeitorWordDatabase
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.LeitorWordRepository
import com.example.engine.AuthorizedWebCaptureEngine
import com.example.engine.BackupIntegrityEngine
import com.example.engine.DarkMoonEngine
import com.example.engine.DocumentParserEngine
import com.example.engine.DocxExporterEngine
import com.example.engine.GlossaryProvider
import com.example.engine.LocalOcrEngine
import com.example.engine.LocalTranslatorEngine
import com.example.engine.TranslationCacheStore
import com.example.worker.JobOrchestrator
import com.example.worker.ProcessingWorker
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: LeitorWordDatabase = LeitorWordDatabase.getInstance(appContext)
    val repository: LeitorWordRepository = LeitorWordRepository(
        documentDao = database.documentDao(),
        jobDao = database.processingJobDao(),
        backupDao = database.backupRecordDao(),
        translationCacheDao = database.translationCacheDao(),
        glossaryDao = database.glossaryDao(),
        snapshotDao = database.documentSnapshotDao(),
        webIndexDao = database.webIndexDao(),
        darkMoonWorkDao = database.darkMoonWorkDao(),
        darkMoonAuditDao = database.darkMoonAuditDao()
    )
    val preferences: UserPreferencesRepository = UserPreferencesRepository(appContext)
    val parserEngine: DocumentParserEngine = DocumentParserEngine(appContext)
    val docxExporter: DocxExporterEngine = DocxExporterEngine()
    val darkMoonEngine: DarkMoonEngine = DarkMoonEngine(appContext)
    val ocrEngine: LocalOcrEngine = LocalOcrEngine(appContext)
    val translatorEngine: LocalTranslatorEngine = LocalTranslatorEngine(
        cacheStore = object : TranslationCacheStore {
            override suspend fun lookup(cacheKey: String): String? =
                repository.lookupCachedTranslation(cacheKey)

            override suspend fun save(
                cacheKey: String,
                sourceLangCode: String,
                sourceText: String,
                translatedPtBr: String
            ) {
                repository.saveCachedTranslation(cacheKey, sourceLangCode, sourceText, translatedPtBr)
            }
        },
        glossaryProvider = object : GlossaryProvider {
            override suspend fun getGlossaryTerms() = repository.getGlossarySnapshot()
        }
    )
    val webCaptureEngine: AuthorizedWebCaptureEngine = AuthorizedWebCaptureEngine()
    val backupEngine: BackupIntegrityEngine = BackupIntegrityEngine(repository.moshi)
    val jobOrchestrator: JobOrchestrator = JobOrchestrator(appContext, repository)
}

class LeitorWordApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        runCatching { PDFBoxResourceLoader.init(applicationContext) }
        ProcessingWorker.ensureNotificationChannel(this)
        container = AppContainer(this)
    }
}
