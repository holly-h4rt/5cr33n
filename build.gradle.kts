plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}

// AGP resolves these on the build JVM only; keep them on patched releases without
// changing the libraries packaged in the app.
allprojects {
    buildscript {
        configurations.classpath {
            resolutionStrategy {
                eachDependency {
                    when (requested.group) {
                        "io.netty" -> useVersion("4.1.142.Final")
                        "org.bouncycastle" -> useVersion("1.87")
                    }
                }
                force(
                    "com.google.guava:guava:33.8.0-jre",
                    "org.apache.commons:commons-compress:1.28.0",
                    "org.bitbucket.b_c:jose4j:0.9.7",
                    "org.jdom:jdom2:2.0.6.1",
                )
            }
        }
    }
}
