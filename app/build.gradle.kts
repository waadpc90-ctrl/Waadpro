import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Base64

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.wadepro.kzmrxv"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
  packaging {
    dex { useLegacyPackaging = true }
    jniLibs { useLegacyPackaging = true }
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  // implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  // debugImplementation(libs.androidx.compose.ui.test.manifest)
  // debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

val debugApkPath = layout.buildDirectory.file("outputs/apk/debug/app-debug.apk")
val installerHtmlFile = rootProject.layout.projectDirectory.file("WadePro_APK_Installer.html").asFile
val apkPartsDir = rootProject.layout.projectDirectory.dir("apk_parts").asFile

tasks.register("generateApkDownloadPage") {
  val apkProvider = debugApkPath
  val outHtml = installerHtmlFile
  val partsFolder = apkPartsDir
  doLast {
    val apkFile = apkProvider.get().asFile
    if (apkFile.exists()) {
      println("APK_SIZE_BYTES=${apkFile.length()}")
      val b64 = Base64.getEncoder().encodeToString(apkFile.readBytes())
      val sizeMb = ((apkFile.length() * 10) / (1024 * 1024)) / 10.0

      if (partsFolder.exists()) {
        partsFolder.deleteRecursively()
      }
      partsFolder.mkdirs()

      val chunkSize = 2_400_000 // ~2.4 MB per UTF-8 text file
      val chunks = b64.chunked(chunkSize)
      val scriptTags = StringBuilder()
      chunks.forEachIndexed { idx, part ->
        val partIndex = idx + 1
        val partFile = partsFolder.resolve("apk_part_$partIndex.js")
        partFile.writeText("window.APK_PARTS = window.APK_PARTS || [];\nwindow.APK_PARTS.push(\"$part\");\n")
        scriptTags.append("  <script src=\"apk_parts/apk_part_$partIndex.js\"></script>\n")
      }

      outHtml.writeText(
        """<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>تثبيت تطبيق Wade Pro APK</title>
<style>
  body { background:#0B111E; color:#F1F5F9; font-family:system-ui,sans-serif; display:flex; align-items:center; justify-content:center; min-height:100vh; margin:0; padding:20px; box-sizing:border-box; }
  .card { background:#151F32; border:1px solid rgba(56,189,248,0.3); border-radius:20px; padding:28px 22px; max-width:420px; width:100%; text-align:center; box-shadow:0 16px 40px rgba(0,0,0,0.5); }
  h1 { color:#38BDF8; font-size:22px; margin:0 0 8px; }
  p { color:#94A3B8; font-size:14px; line-height:1.6; margin:0 0 20px; }
  .btn { background:#F59E0B; color:#0B111E; border:none; border-radius:14px; padding:16px 24px; font-size:17px; font-weight:800; cursor:pointer; width:100%; display:block; text-decoration:none; box-sizing:border-box; }
  .meta { margin-top:14px; font-size:12px; color:#64748B; }
</style>
</head>
<body>
  <div class="card">
    <h1>WADE PRO V42 — APK</h1>
    <p>اضغط على الزر أدناه لاستخراج وتنزيل ملف التثبيت الرسمي <b>WadePro.apk</b> مباشرة على هاتفك.</p>
    <button class="btn" onclick="downloadApk()">تنزيل ملف WadePro.apk الآن</button>
    <div class="meta" id="status">الحجم: $sizeMb MB (${chunks.size} أجزاء مدمجة)</div>
  </div>
$scriptTags<script>
function downloadApk() {
  const status = document.getElementById('status');
  if (!window.APK_PARTS || window.APK_PARTS.length < ${chunks.size}) {
    status.textContent = 'تأكد من فك ضغط مجلد apk_parts بجانب هذا الملف أولاً.';
    return;
  }
  status.textContent = 'جاري تجميع واستخراج ملف WadePro.apk...';
  setTimeout(() => {
    const fullB64 = window.APK_PARTS.join('');
    const bin = atob(fullB64);
    const len = bin.length;
    const bytes = new Uint8Array(len);
    for (let i = 0; i < len; i++) bytes[i] = bin.charCodeAt(i);
    const blob = new Blob([bytes], { type: 'application/vnd.android.package-archive' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'WadePro.apk';
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    status.textContent = 'تم استخراج وتنزيل WadePro.apk بنجاح!';
  }, 50);
}
window.onload = () => {
  if (window.APK_PARTS && window.APK_PARTS.length === ${chunks.size}) {
    setTimeout(downloadApk, 400);
  }
};
</script>
</body>
</html>"""
      )
      println("GENERATED_CHUNKS=${chunks.size} HTML_SIZE=${outHtml.length()}")
    } else {
      println("APK_NOT_FOUND")
    }
  }
}

