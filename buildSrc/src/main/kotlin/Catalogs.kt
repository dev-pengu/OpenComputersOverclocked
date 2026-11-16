import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

// Precompiled script plugins don't get the generated `libs`/`forge` catalog accessors, so look them up by name.
val Project.libsCatalog: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

val Project.forgeCatalog: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("forge")

fun VersionCatalog.version(alias: String): String = findVersion(alias).get().requiredVersion
