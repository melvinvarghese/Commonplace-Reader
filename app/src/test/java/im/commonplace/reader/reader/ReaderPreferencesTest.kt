package im.commonplace.reader.reader

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import im.commonplace.reader.data.EpubTypography
import im.commonplace.reader.data.ReaderPreferences
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class ReaderPreferencesTest {
    @Test fun darkReadingSurvivesStoreRestart() = runBlocking {
        verifyRestart(
            change = {
                assertFalse(observeDarkReading().first())
                setDarkReading(true)
            },
            verify = { assertTrue(observeDarkReading().first()) },
        )
    }

    @Test fun epubTypographySurvivesStoreRestart() = runBlocking {
        val typography = EpubTypography(textScale = 1.2, lineHeight = 1.6, pageMargins = 0.75)
        verifyRestart(
            change = {
                assertEquals(EpubTypography(), observeEpubTypography().first())
                setEpubTypography(typography)
            },
            verify = { assertEquals(typography, observeEpubTypography().first()) },
        )
    }

    private suspend fun verifyRestart(
        change: suspend ReaderPreferences.() -> Unit,
        verify: suspend ReaderPreferences.() -> Unit,
    ) {
        val directory = Files.createTempDirectory("reader-preferences").toFile()
        val file = File(directory, "reader.preferences_pb")
        suspend fun useStore(action: suspend ReaderPreferences.() -> Unit) {
            val job = SupervisorJob()
            val data = PreferenceDataStoreFactory.create(
                scope = CoroutineScope(job + Dispatchers.IO),
                produceFile = { file },
            )
            try {
                ReaderPreferences(data).action()
            } finally {
                job.cancelAndJoin()
            }
        }
        try {
            useStore(change)
            useStore(verify)
        } finally {
            directory.deleteRecursively()
        }
    }
}
