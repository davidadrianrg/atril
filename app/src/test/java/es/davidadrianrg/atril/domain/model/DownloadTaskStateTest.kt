package es.davidadrianrg.atril.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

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
}
