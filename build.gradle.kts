plugins { java }

group = "com.ecowild"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.build.+")
}

java { toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }

tasks {
    compileJava { options.encoding = "UTF-8" }
    processResources {
        filesMatching("plugin.yml") { expand("version" to project.version) }
    }
    jar { archiveFileName.set("EcoWildPlus.jar") }
}
