package io.github.mikejhill.activityworkbench.architecture.tests

import com.lemonappdev.konsist.api.Konsist
import org.junit.jupiter.api.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Module and package naming, checked on every source file:
 *
 * - every module directory is named `activity-workbench-<part>-<part>…`, after the root project;
 * - every file in module `activity-workbench-a-b` lives in package `io.github.mikejhill.activityworkbench.a.b`
 *   (or below it), so the package says which module a class comes from;
 * - no module's package is a prefix of another's, so packages never overlap across modules.
 */
class ModulePackageRulesTest {
    private val files = Konsist.scopeFromProject().files.filter { it.path.contains("${File.separator}src${File.separator}") }

    private fun moduleOf(path: String): String? =
        path
            .split(File.separatorChar, '/')
            .firstOrNull { it.startsWith(MODULE_PREFIX) }

    @Test
    fun `every source file sits in a module named after the root project`() {
        assertTrue(files.size > MIN_FILES, "Konsist found only ${files.size} source files; the scan is broken")
        val outside = files.filter { moduleOf(it.path) == null }.map { it.path }
        assertEquals(emptyList(), outside)
    }

    @Test
    fun `every file's package is derived exactly from its module name`() {
        val mismatched =
            files.mapNotNull { file ->
                val expected = packageFor(moduleOf(file.path) ?: return@mapNotNull null)
                val actual = file.packagee?.name.orEmpty()
                if (actual == expected || actual.startsWith("$expected.")) null else "${file.path}: $actual (expected $expected)"
            }
        assertEquals(emptyList(), mismatched)
    }

    @Test
    fun `no module's package contains another's`() {
        val packages = files.mapNotNull { moduleOf(it.path) }.distinct().map(::packageFor)
        val overlaps = packages.flatMap { a -> packages.filter { b -> a != b && b.startsWith("$a.") }.map { b -> "$a contains $b" } }
        assertTrue(overlaps.isEmpty(), overlaps.joinToString())
    }

    @Test
    fun `the mapping turns hyphens into package segments`() {
        assertEquals("io.github.mikejhill.activityworkbench.core.domain", packageFor("activity-workbench-core-domain"))
        assertEquals("io.github.mikejhill.activityworkbench.platform.launcher", packageFor("activity-workbench-platform-launcher"))
    }

    private companion object {
        const val MODULE_PREFIX = "activity-workbench-"
        const val MIN_FILES = 60
        const val ROOT_PACKAGE = "io.github.mikejhill.activityworkbench"

        fun packageFor(module: String): String = ROOT_PACKAGE + "." + module.removePrefix(MODULE_PREFIX).replace('-', '.')
    }
}
