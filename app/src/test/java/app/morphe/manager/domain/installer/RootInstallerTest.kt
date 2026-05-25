package app.morphe.manager.domain.installer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class RootInstallerTest {
    @Test
    fun shellLiteralKeepsMetadataShellSyntaxInert() {
        val payload = "\"; printf vulnerable > \"\$PROOF\"; #"
        val unsafeAssignment = "version=\"$payload\""
        val safeAssignment = "version=${RootInstaller.shellLiteral(payload)}"

        assertTrue(runsInjectedCommand(unsafeAssignment))
        assertFalse(runsInjectedCommand(safeAssignment))
    }

    @Test
    fun modulePropValueRemovesLineBreakingCharacters() {
        val value = "good\nname\rwith\u0000breaks"

        assertFalse(RootInstaller.modulePropValue(value).contains(Regex("[\\r\\n\\u0000]")))
    }

    private fun runsInjectedCommand(assignment: String): Boolean {
        val tempDir = Files.createTempDirectory("morphe-root-metadata-test")
        val script = tempDir.resolve("assignment.sh")
        val marker = tempDir.resolve("marker")

        try {
            Files.writeString(script, "$assignment\n")

            val process = ProcessBuilder("sh", script.toString())
                .apply { environment()["PROOF"] = marker.toString() }
                .start()

            assertEquals(0, process.waitFor())

            return Files.exists(marker)
        } finally {
            tempDir.toFile().deleteRecursively()
        }
    }
}
