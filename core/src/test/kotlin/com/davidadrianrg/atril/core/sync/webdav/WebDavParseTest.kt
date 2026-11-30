package com.davidadrianrg.atril.core.sync.webdav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El multistatus de los servidores WebDAV usa prefijos de namespace
 * (Nextcloud: `D:response`; Apache: `response`). El parser debe entender
 * ambos o la carpeta parecería vacía y el sync no vería los saves remotos.
 */
class WebDavParseTest {

    @Test fun `parses prefixed multistatus (nextcloud style)`() {
        val xml = """
            <?xml version="1.0"?>
            <d:multistatus xmlns:d="DAV:">
              <d:response>
                <d:href>/remote.php/dav/files/user/AtrilSaves/</d:href>
                <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop></d:propstat>
              </d:response>
              <d:response>
                <d:href>/remote.php/dav/files/user/AtrilSaves/game.srm</d:href>
                <d:propstat><d:prop>
                  <d:getcontentlength>2048</d:getcontentlength>
                  <d:getlastmodified>Mon, 16 Nov 2026 22:00:00 GMT</d:getlastmodified>
                  <d:resourcetype/>
                </d:prop></d:propstat>
              </d:response>
            </d:multistatus>
        """.trimIndent().toByteArray()
        val entries = parseMultistatus(xml, "/remote.php/dav/files/user/AtrilSaves/")
        assertEquals(1, entries.size)
        assertEquals("game.srm", entries.first().name)
        assertEquals(2048L, entries.first().sizeBytes)
        assertTrue(entries.first().lastModifiedHttp!!.contains("GMT"))
    }

    @Test fun `parses unprefixed multistatus (apache style)`() {
        val xml = """
            <?xml version="1.0"?>
            <multistatus xmlns="DAV:">
              <response>
                <href>/AtrilSaves/</href>
                <propstat><prop><resourcetype><collection/></resourcetype></prop></propstat>
              </response>
              <response>
                <href>/AtrilSaves/other.sav</href>
                <propstat><prop>
                  <getcontentlength>512</getcontentlength>
                  <getlastmodified>Tue, 17 Nov 2026 10:00:00 GMT</getlastmodified>
                  <resourcetype/>
                </prop></propstat>
              </response>
            </multistatus>
        """.trimIndent().toByteArray()
        val entries = parseMultistatus(xml, "/AtrilSaves/")
        assertEquals(1, entries.size)
        assertEquals("other.sav", entries.first().name)
        assertEquals(512L, entries.first().sizeBytes)
    }

    @Test fun `tolerates broken xml returning empty`() {
        assertTrue(parseMultistatus("<<<garbage".toByteArray(), "/x/").isEmpty())
    }
}
