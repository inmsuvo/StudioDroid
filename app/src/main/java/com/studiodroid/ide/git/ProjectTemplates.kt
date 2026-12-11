package com.studiodroid.ide.git

enum class ProjectTemplate(val id: String, val label: String, val subtitle: String) {
    COMPOSE("compose", "Empty Activity (Compose)", "Kotlin + Jetpack Compose + Material 3"),
    VIEWS_JAVA("views_java", "Empty Views (XML/Java)", "Java + AppCompat XML layout"),
}

object ProjectTemplates {

    fun generateFiles(
        appName: String,
        packageName: String,
        template: ProjectTemplate,
    ): Map<String, String> {
        val pkgPath = packageName.replace('.', '/')
        val common = linkedMapOf(
            "settings.gradle.kts" to settingsGradle(appName),
            "gradle.properties" to gradleProperties(),
            ".gitignore" to gitIgnore(),
            ".github/workflows/build.yml" to workflowYml(appName),
        )

        when (template) {
            ProjectTemplate.COMPOSE -> {
                common["build.gradle.kts"] = rootBuildGradleCompose()
                common["app/build.gradle.kts"] = appBuildGradleCompose(packageName)
                common["app/src/main/AndroidManifest.xml"] = manifestXml(appName)
                common["app/src/main/res/values/strings.xml"] = stringsXml(appName)
                common["app/src/main/java/$pkgPath/MainActivity.kt"] = composeMainActivity(packageName, appName)
            }
            ProjectTemplate.VIEWS_JAVA -> {
                common["build.gradle.kts"] = rootBuildGradleJava()
                common["app/build.gradle.kts"] = appBuildGradleJava(packageName)
                common["app/src/main/AndroidManifest.xml"] = manifestXml(appName)
                common["app/src/main/res/values/strings.xml"] = stringsXml(appName)
                common["app/src/main/res/layout/activity_main.xml"] = activityMainXml(appName)
                common["app/src/main/java/$pkgPath/MainActivity.java"] = javaMainActivity(packageName)
            }
        }
        return common
    }

    fun workflowYml(appName: String): String = """
        name: Build $appName

        on:
          workflow_dispatch:
          push:
            branches: [ main ]

        jobs:
          build:
            runs-on: ubuntu-latest
            steps:
              - name: Checkout
                uses: actions/checkout@v4

              - name: Set up JDK 17
                uses: actions/setup-java@v4
                with:
                  distribution: temurin
                  java-version: 17

              - name: Set up Android SDK
                uses: android-actions/setup-android@v4
                with:
                  packages: 'platform-tools'

              - name: Set up Gradle
                uses: gradle/actions/setup-gradle@v4
                with:
                  gradle-version: '8.13'

              - name: Assemble Debug APK
                run: gradle assembleDebug --stacktrace

              - name: Upload Debug APK
                uses: actions/upload-artifact@v4
                with:
                  name: app-debug-apk
                  path: app/build/outputs/apk/debug/*.apk
    """.trimIndent() + "\n"

    private fun settingsGradle(appName: String): String = """
        pluginManagement {
            repositories {
                google()
                mavenCentral()
                gradlePluginPortal()
            }
        }
        dependencyResolutionManagement {
            repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
            repositories {
                google()
                mavenCentral()
            }
        }
        rootProject.name = "$appName"
        include(":app")
    """.trimIndent() + "\n"

    private fun gradleProperties(): String = """
        org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
        android.useAndroidX=true
        kotlin.code.style=official
        android.nonTransitiveRClass=true
    """.trimIndent() + "\n"

    private fun gitIgnore(): String = """
        .gradle/
        build/
        app/build/
        local.properties
        *.iml
        .idea/
    """.trimIndent() + "\n"

    private fun rootBuildGradleCompose(): String = """
        plugins {
            id("com.android.application") version "8.13.1" apply false
            id("org.jetbrains.kotlin.android") version "2.2.21" apply false
            id("org.jetbrains.kotlin.plugin.compose") version "2.2.21" apply false
        }
    """.trimIndent() + "\n"

    private fun appBuildGradleCompose(packageName: String): String = """
        plugins {
            id("com.android.application")
            id("org.jetbrains.kotlin.android")
            id("org.jetbrains.kotlin.plugin.compose")
        }

        android {
            namespace = "$packageName"
            compileSdk = 36

            defaultConfig {
                applicationId = "$packageName"
                minSdk = 26
                targetSdk = 36
                versionCode = 1
                versionName = "1.0"
            }

            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }

            kotlin {
                compilerOptions {
                    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
                }
            }

            buildFeatures {
                compose = true
            }
        }

        dependencies {
            implementation("androidx.core:core-ktx:1.16.0")
            implementation("androidx.activity:activity-compose:1.10.1")
            implementation(platform("androidx.compose:compose-bom:2026.06.00"))
            implementation("androidx.compose.ui:ui")
            implementation("androidx.compose.material3:material3")
        }
    """.trimIndent() + "\n"

    private fun rootBuildGradleJava(): String = """
        plugins {
            id("com.android.application") version "8.13.1" apply false
        }
    """.trimIndent() + "\n"

    private fun appBuildGradleJava(packageName: String): String = """
        plugins {
            id("com.android.application")
        }

        android {
            namespace = "$packageName"
            compileSdk = 36

            defaultConfig {
                applicationId = "$packageName"
                minSdk = 26
                targetSdk = 36
                versionCode = 1
                versionName = "1.0"
            }

            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
        }

        dependencies {
            implementation("androidx.appcompat:appcompat:1.7.0")
            implementation("com.google.android.material:material:1.12.0")
        }
    """.trimIndent() + "\n"

    private fun manifestXml(appName: String): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <manifest xmlns:android="http://schemas.android.com/apk/res/android">
            <application
                android:label="@string/app_name"
                android:theme="@android:style/Theme.Material.Light.NoActionBar">
                <activity
                    android:name=".MainActivity"
                    android:exported="true">
                    <intent-filter>
                        <action android:name="android.intent.action.MAIN" />
                        <category android:name="android.intent.category.LAUNCHER" />
                    </intent-filter>
                </activity>
            </application>
        </manifest>
    """.trimIndent() + "\n"

    private fun stringsXml(appName: String): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <resources>
            <string name="app_name">$appName</string>
        </resources>
    """.trimIndent() + "\n"

    private fun composeMainActivity(packageName: String, appName: String): String = """
        package $packageName

        import android.os.Bundle
        import androidx.activity.ComponentActivity
        import androidx.activity.compose.setContent
        import androidx.compose.foundation.layout.Box
        import androidx.compose.foundation.layout.fillMaxSize
        import androidx.compose.material3.MaterialTheme
        import androidx.compose.material3.Surface
        import androidx.compose.material3.Text
        import androidx.compose.ui.Alignment
        import androidx.compose.ui.Modifier

        class MainActivity : ComponentActivity() {
            override fun onCreate(savedInstanceState: Bundle?) {
                super.onCreate(savedInstanceState)
                setContent {
                    MaterialTheme {
                        Surface(modifier = Modifier.fillMaxSize()) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Hello from $appName!")
                            }
                        }
                    }
                }
            }
        }
    """.trimIndent() + "\n"

    private fun activityMainXml(appName: String): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
            android:layout_width="match_parent"
            android:layout_height="match_parent">

            <TextView
                android:id="@+id/greetingText"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_gravity="center"
                android:text="Hello from $appName!"
                android:textSize="20sp" />
        </FrameLayout>
    """.trimIndent() + "\n"

    private fun javaMainActivity(packageName: String): String = """
        package $packageName;

        import android.app.Activity;
        import android.os.Bundle;

        public class MainActivity extends Activity {
            @Override
            protected void onCreate(Bundle savedInstanceState) {
                super.onCreate(savedInstanceState);
                setContentView(R.layout.activity_main);
            }
        }
    """.trimIndent() + "\n"
}
