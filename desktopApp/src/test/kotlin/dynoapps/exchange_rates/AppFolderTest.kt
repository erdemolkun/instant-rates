package dynoapps.exchange_rates

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class AppFolderTest {

    private fun folder(osName: String, vararg environment: Pair<String, String>) =
        appFolder(osName, home = "/home/me", environment = environment.toMap()::get)

    @Test
    fun eachSystemHasItsOwnPlace() {
        assertEquals(File("/home/me/Library/Application Support/Instant Rates"), folder("Mac OS X"))
        assertEquals(File("/home/me/.local/share/Instant Rates"), folder("Linux"))
        assertEquals(File("/data/Instant Rates"), folder("Linux", "XDG_DATA_HOME" to "/data"))
        assertEquals(File("/roaming/Instant Rates"), folder("Windows 11", "APPDATA" to "/roaming"))
    }
}
