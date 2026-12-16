package io.github.mikejhill.activityworkbench.architecture.tests

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.architecture.KoArchitectureCreator.assertArchitecture
import com.lemonappdev.konsist.api.architecture.Layer
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Test

private const val ROOT = "io.github.mikejhill.activityworkbench"

/**
 * The dependency rule, checked on source: inner layers never know about outer ones.
 *
 * ```
 *   feature ─┐                ┌─ data
 *            ├─▶ application ─▶ domain ─▶ intent model, catalogue
 *   app ─────┘                └─ platform
 * ```
 *
 * Gradle module dependencies already make most violations uncompilable; these tests document
 * the rule and catch the cases Gradle cannot.
 */
class LayerRulesTest {
    private val production = Konsist.scopeFromProduction()

    @Test
    fun `layers depend only inward`() {
        production.assertArchitecture {
            val intent = Layer("Intent", "$ROOT.core.intent..")
            val catalogue = Layer("Catalogue", "$ROOT.core.catalogue..")
            val domain = Layer("Domain", "$ROOT.core.domain..")
            val application = Layer("Application", "$ROOT.core.application..")
            val storage = Layer("Storage", "$ROOT.data..")
            val platform = Layer("Platform", "$ROOT.platform..")
            val feature = Layer("Feature", "$ROOT.feature..")

            intent.dependsOnNothing()
            catalogue.dependsOn(intent)
            domain.dependsOn(intent)
            application.dependsOn(domain, intent, catalogue)
            storage.dependsOn(application, domain, intent)
            platform.dependsOn(application, domain, intent)
            feature.dependsOn(application, domain, intent, catalogue)
        }
    }

    @Test
    fun `the core modules are pure Kotlin`() {
        production
            .files
            .filter { it.packagee?.name?.startsWith("$ROOT.core.") == true }
            .assertFalse { file -> file.imports.any { it.name.startsWith("android") } }
    }

    @Test
    fun `storage adapters are named for their technology`() {
        production
            .classes()
            .filter { it.resideInPackage("$ROOT.data..") }
            .withNameEndingWith("Store", "Index", "History")
            .assertTrue { it.name.startsWith("Room") }
    }

    @Test
    fun `view models live in feature modules`() {
        production
            .classes()
            .withNameEndingWith("ViewModel")
            .assertTrue { it.resideInPackage("$ROOT.feature..") }
    }

    @Test
    fun `test classes are named for what they test`() {
        Konsist
            .scopeFromTest()
            .classes(includeNested = false)
            .filter { klass -> klass.functions().any { fn -> fn.annotations.any { it.name == "Test" } } }
            .assertTrue { it.name.endsWith("Test") }
    }
}
