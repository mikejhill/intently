import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

plugins {
    alias(libs.plugins.workbench.android.application)
    alias(libs.plugins.workbench.android.compose)
}

android {
    namespace = "io.github.mikejhill.activityworkbench.app"

    defaultConfig {
        applicationId = "io.github.mikejhill.activityworkbench"
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

/** Copies the repository's catalogue/ JSON files into the APK's assets under catalogue/. */
abstract class BundleCatalogueTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val source: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun bundle() {
        val root = source.get().asFile
        val target = output.get().asFile.resolve("catalogue")
        output.get().asFile.deleteRecursively()
        root
            .walkTopDown()
            .filter { it.isFile && it.extension == "json" && it.parentFile.name != "schema" }
            .forEach { file ->
                file.copyTo(target.resolve(file.relativeTo(root).invariantSeparatorsPath), overwrite = true)
            }
    }
}

val bundleCatalogue =
    tasks.register<BundleCatalogueTask>("bundleCatalogue") {
        source.set(rootProject.layout.projectDirectory.dir("catalogue"))
    }

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(bundleCatalogue, BundleCatalogueTask::output)
    }
}

dependencies {
    implementation(projects.activityWorkbenchCoreApplication)
    implementation(projects.activityWorkbenchDataStorage)
    implementation(projects.activityWorkbenchPlatformPackages)
    implementation(projects.activityWorkbenchPlatformLauncher)
    implementation(projects.activityWorkbenchPlatformShortcuts)
    implementation(projects.activityWorkbenchFeatureCommon)
    implementation(projects.activityWorkbenchFeatureBrowse)
    implementation(projects.activityWorkbenchFeatureEditor)
    implementation(projects.activityWorkbenchFeatureSaved)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(projects.activityWorkbenchCoreTesting)
}
