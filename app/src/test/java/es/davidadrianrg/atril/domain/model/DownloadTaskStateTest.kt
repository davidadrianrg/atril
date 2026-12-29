package es.davidadrianrg.atril.domain.model

import com.google.common.truth.Truth.assertThat
import es.davidadrianrg.atril.core.i18n.I18n
import org.junit.Test
import java.util.Locale

/**
 * Unit tests for [DownloadTask] state flags, especially [DownloadTask.isQueued].
 */
class DownloadTaskStateTest {

    private fun task(
        isRunning: Boolean = false,
        isCompleted: Boolean = false,
        isFailed: Boolean = false,
    ) = DownloadTask(
        romId = 1,
        romName = "Test Game",
        fileName = "test.rom",
        platformSlug = "nes",
        workId = "work-1",
        isRunning = isRunning,
        isCompleted = isCompleted,
        isFailed = isFailed,
    )

    @Test
    fun `default task is queued`() {
        val t = task()
        assertThat(t.isQueued).isTrue()
        assertThat(t.isRunning).isFalse()
        assertThat(t.isCompleted).isFalse()
        assertThat(t.isFailed).isFalse()
    }

    @Test
    fun `running task is not queued`() {
        assertThat(task(isRunning = true).isQueued).isFalse()
    }

    @Test
    fun `completed task is not queued`() {
        assertThat(task(isCompleted = true).isQueued).isFalse()
    }

    @Test
    fun `failed task is not queued`() {
        assertThat(task(isFailed = true).isQueued).isFalse()
    }

    @Test
    fun `running task shows byte detail with speed and eta`() {
        val previous = I18n.locale
        try {
            I18n.locale = Locale.ENGLISH
            val t = DownloadTask(
                romId = 1,
                romName = "Test Game",
                fileName = "test.rom",
                platformSlug = "nes",
                workId = "work-1",
                isRunning = true,
                downloadedBytes = 1L shl 30,
                totalBytes = 3L shl 30,
                speedBps = 512L * 1024 * 1024, // 512 MB/s → 2 GB restantes = 4 s
            )
            assertThat(t.byteDetail).isEqualTo("1.0 GB / 3.0 GB · 512.0 MB/s · ~4 s left")
        } finally {
            I18n.locale = previous
        }
    }

    @Test
    fun `byte detail omits eta when nothing remains or task is not running`() {
        val previous = I18n.locale
        try {
            I18n.locale = Locale.ENGLISH
            val done = DownloadTask(
                romId = 1,
                romName = "Test Game",
                fileName = "test.rom",
                platformSlug = "nes",
                workId = "work-1",
                isRunning = true,
                isCompleted = true,
                downloadedBytes = 100L,
                totalBytes = 100L,
                speedBps = 100L,
            )
            assertThat(done.byteDetail).isEqualTo("100 B / 100 B · 100 B/s")

            val queued = done.copy(isCompleted = false, isRunning = false, downloadedBytes = 0L)
            assertThat(queued.byteDetail).isEqualTo("0 B / 100 B · 100 B/s")

            val noTotal = queued.copy(totalBytes = 0L)
            assertThat(noTotal.byteDetail).isEmpty()
        } finally {
            I18n.locale = previous
        }
    }
}
