plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.masjidscreen.test"
    compileSdk = 34

    defaultConfig {
        applicationId = "app.masjidscreen.tv"
        minSdk = 26
        targetSdk = 34
        versionCode = 11
        versionName = "1.1"
    }

    // توقيع نسخة المتجر: القيم تأتي من أسرار GitHub (لا تُكتب في الكود)
    signingConfigs {
        create("upload") {
            val ks = System.getenv("UPLOAD_KEYSTORE_FILE")
            if (ks != null && file(ks).exists()) {
                storeFile = file(ks)
                storePassword = System.getenv("UPLOAD_STORE_PASSWORD")
                keyAlias = System.getenv("UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildFeatures {
        buildConfig = true
    }

    // نسختان: المتجر (الوضع الدائم مطفأ في البداية) والرابط المباشر للبوكس (مفعّل في البداية)
    flavorDimensions += "dist"
    productFlavors {
        create("play") {
            dimension = "dist"
            buildConfigField("boolean", "KEEP_DEFAULT", "false")
        }
        create("direct") {
            dimension = "dist"
            buildConfigField("boolean", "KEEP_DEFAULT", "false")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (System.getenv("UPLOAD_KEYSTORE_FILE") != null) {
                signingConfig = signingConfigs.getByName("upload")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // حساب مواقيت الصلاة داخل الجهاز (بدون نت)
    implementation("com.batoulapps.adhan:adhan:1.2.1")
    // سيرفر صغير داخل التلفزيون لصفحة الإعداد
    implementation("org.nanohttpd:nanohttpd:2.3.1")
    // رسم الباركود
    implementation("com.google.zxing:core:3.5.3")
}
