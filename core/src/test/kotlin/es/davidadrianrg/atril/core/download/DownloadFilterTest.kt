package es.davidadrianrg.atril.core.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadFilterTest {

    private data class Item(val id: String, val running: Boolean, val queued: Boolean, val failed: Boolean, val completed: Boolean)

    private val items = listOf(
        Item("running-1", running = true, queued = false, failed = false, completed = false),
        Item("queued-1", running = false, queued = true, failed = false, completed = false),
        Item("failed-1", running = false, queued = false, failed = true, completed = false),
        Item("completed-1", running = false, queued = false, failed = false, completed = true),
        Item("completed-2", running = false, queued = false, failed = false, completed = true),
    )

    private fun apply(filter: DownloadFilter): List<String> = filterDownloads(
        items,
        filter,
        active = { it.running || it.queued },
        failed = { it.failed },
        completed = { it.completed },
    ).map { it.id }

    @Test
    fun `ALL returns everything in input order`() {
        assertEquals(
            listOf("running-1", "queued-1", "failed-1", "completed-1", "completed-2"),
            apply(DownloadFilter.ALL),
        )
    }

    @Test
    fun `ACTIVE includes running and queued items`() {
        assertEquals(listOf("running-1", "queued-1"), apply(DownloadFilter.ACTIVE))
    }

    @Test
    fun `FAILED returns only failed items`() {
        assertEquals(listOf("failed-1"), apply(DownloadFilter.FAILED))
    }

    @Test
    fun `COMPLETED returns only completed items`() {
        assertEquals(listOf("completed-1", "completed-2"), apply(DownloadFilter.COMPLETED))
    }

    @Test
    fun `a completed item never appears in ACTIVE`() {
        val active = apply(DownloadFilter.ACTIVE)
        assertTrue("completed-1" !in active)
        assertTrue("completed-2" !in active)
    }

    @Test
    fun `empty list stays empty for every filter`() {
        for (filter in DownloadFilter.entries) {
            val result = filterDownloads(
                emptyList<Item>(),
                filter,
                active = { it.running || it.queued },
                failed = { it.failed },
                completed = { it.completed },
            )
            assertTrue(result.isEmpty())
        }
    }
}
