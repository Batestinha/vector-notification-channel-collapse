plugins {
    id("com.android.application")
}

android {
    namespace = "dev.diogo.notificationchannelcollapse"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.diogo.notificationchannelcollapse"
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    compileOnly(project(":xposed-api-stubs"))
}
