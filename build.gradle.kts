plugins {
    java
    eclipse
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

javafx {
    version = "25"
    modules("javafx.controls", "javafx.media")
}

application {
    mainClass.set("com.tayek.mf.MfLauncher")
}

tasks.jar {
    from("LICENSE") { into("META-INF") }
}

distributions {
    main {
        contents {
            from("LICENSE", "README.md")
        }
    }
}

sourceSets {
    main {
        java.setSrcDirs(listOf("src"))
        resources.setSrcDirs(listOf("resources"))
    }
    test {
        java.setSrcDirs(listOf("tst"))
        resources.setSrcDirs(listOf("tst-resources"))
    }
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.register<JavaExec>("sgfCorpus") {
    group = "verification"
    description = "Parse an SGF directory and report accepted and rejected files"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.tayek.mf.SgfCorpus")
    val sgfDir = providers.gradleProperty("sgfDir")
    doFirst {
        if (!sgfDir.isPresent) {
            throw GradleException("usage: ./gradlew sgfCorpus -PsgfDir=../rtgo/data")
        }
        args(sgfDir.get())
    }
}
