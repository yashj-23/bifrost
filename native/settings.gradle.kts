// Bifrost native test app (glow-plan step 3): the same Home, Playbook folders and zoom as the web app, drawn with
// Jetpack Compose, to measure on the Galaxy M13 whether native keeps the full look smooth. Not the real app.
pluginManagement { repositories { google(); mavenCentral() } } // plugins.gradle.org is very slow from here
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "bifrost-native-test"
include(":app")
