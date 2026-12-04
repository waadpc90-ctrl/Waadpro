import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.util.Base64
import javax.imageio.ImageIO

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
        partFile.writeText("window.APK_PARTS = window.APK_PARTS || {};\nwindow.APK_PARTS[$partIndex] = \"$part\";\n")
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
  * { box-sizing: border-box; }
  body { background:#0B111E; color:#F1F5F9; font-family:system-ui,-apple-system,sans-serif; display:flex; align-items:center; justify-content:center; min-height:100vh; margin:0; padding:16px; }
  .card { background:#151F32; border:1px solid rgba(56,189,248,0.35); border-radius:20px; padding:24px 20px; max-width:440px; width:100%; text-align:center; box-shadow:0 16px 40px rgba(0,0,0,0.55); }
  h1 { color:#38BDF8; font-size:22px; margin:0 0 8px; }
  p { color:#94A3B8; font-size:14px; line-height:1.65; margin:0 0 16px; }
  .btn { background:#F59E0B; color:#0B111E; border:none; border-radius:14px; padding:15px 20px; font-size:16px; font-weight:800; cursor:pointer; width:100%; display:block; text-decoration:none; margin-top:10px; }
  .btn-blue { background:#0284C7; color:#FFFFFF; }
  .btn-outline { background:transparent; color:#38BDF8; border:1px solid rgba(56,189,248,0.5); }
  .btn:disabled { opacity:0.5; cursor:not-allowed; }
  .hidden { display:none !important; }
  .status { margin-top:14px; padding:12px; border-radius:12px; background:rgba(15,23,42,0.75); border:1px solid rgba(148,163,184,0.2); font-size:13px; color:#CBD5E1; line-height:1.6; }
  .ok { color:#34D399; border-color:rgba(52,211,153,0.4); }
  .warn { color:#FBBF24; border-color:rgba(251,191,36,0.4); }
  .err { color:#F87171; border-color:rgba(248,113,113,0.4); }
  .hint { margin-top:12px; font-size:12px; color:#94A3B8; text-align:right; background:rgba(2,132,199,0.1); padding:10px 12px; border-radius:10px; line-height:1.6; }
</style>
</head>
<body>
  <div class="card">
    <h1>WADE PRO V42 — APK</h1>
    <p id="subtitle">جاري فحص أجزاء ملف التطبيق ($sizeMb MB)...</p>

    <div id="pickerSection" class="hidden">
      <div class="hint">
        <b>ملاحظة للهواتف:</b> نظام أندرويد يمنع المتصفح من قراءة المجلدات تلقائياً عند فتح الملف مباشرة.<br>
        1) اضغط الزر الأزرق أدناه.<br>
        2) ادخل إلى مجلد <b>apk_parts</b>.<br>
        3) اختر <b>تحديد الكل</b> (${chunks.size} ملفات) ثم <b>فتح</b>.
      </div>
      <label class="btn btn-blue" for="partsInput">اختيار ملفات مجلد apk_parts (${chunks.size} ملفات)</label>
      <input id="partsInput" type="file" multiple accept=".js,text/javascript,application/javascript,*/*" class="hidden">
    </div>

    <a id="downloadLink" class="btn hidden" href="#" download="WadePro.apk">تنزيل ملف WadePro.apk الآن</a>
    <button id="shareBtn" class="btn btn-outline hidden" type="button">حفظ أو مشاركة WadePro.apk</button>

    <div class="status" id="status">الحجم المتوقع: $sizeMb MB (${chunks.size} أجزاء)</div>
    <div class="hint">
      <b>تنبيه مهم:</b> افتح هذه الصفحة عبر متصفح <b>Google Chrome</b> (كروم) وليس عبر «عارض HTML» الافتراضي في مدير الملفات.
    </div>
  </div>

$scriptTags<script>
const EXPECTED_PARTS = ${chunks.size};
let readyBlob = null;
let readyUrl = null;

function setStatus(msg, cls) {
  const el = document.getElementById('status');
  el.textContent = msg;
  el.className = 'status' + (cls ? ' ' + cls : '');
}

function decodeBase64Chunk(b64) {
  const clean = b64.replace(/\s+/g, '');
  const bin = atob(clean);
  const len = bin.length;
  const bytes = new Uint8Array(len);
  for (let i = 0; i < len; i++) {
    bytes[i] = bin.charCodeAt(i);
  }
  return bytes;
}

function buildApkFromMap(partsMap) {
  try {
    setStatus('جاري تجميع ملف WadePro.apk (انتظر ثوانٍ قليلة)...', 'warn');
    const byteChunks = [];
    let totalBytes = 0;
    for (let i = 1; i <= EXPECTED_PARTS; i++) {
      const partB64 = partsMap[i];
      if (!partB64) {
        setStatus('الجزء رقم ' + i + ' مفقود. تأكد من تحديد جميع ملفات مجلد apk_parts (' + EXPECTED_PARTS + ' ملفات).', 'err');
        return;
      }
      const arr = decodeBase64Chunk(partB64);
      byteChunks.push(arr);
      totalBytes += arr.length;
    }

    // Verify ZIP/APK magic bytes: PK (0x50 0x4B 0x03 0x04)
    const first = byteChunks[0];
    if (!first || first[0] !== 0x50 || first[1] !== 0x4B || first[2] !== 0x03 || first[3] !== 0x04) {
      setStatus('خطأ في تجميع الملف: الترويسة غير صالحة.', 'err');
      return;
    }

    if (readyUrl) URL.revokeObjectURL(readyUrl);
    readyBlob = new Blob(byteChunks, { type: 'application/vnd.android.package-archive' });
    readyUrl = URL.createObjectURL(readyBlob);

    const link = document.getElementById('downloadLink');
    link.href = readyUrl;
    link.download = 'WadePro.apk';
    link.classList.remove('hidden');

    document.getElementById('pickerSection').classList.add('hidden');
    document.getElementById('subtitle').textContent = 'تم تجهيز ملف التطبيق بنجاح! اضغط الزر الذهبي للتنزيل.';
    const mb = (totalBytes / (1024 * 1024)).toFixed(2);
    setStatus('جاهز للتنزيل! الحجم الفعلي: ' + mb + ' MB — اضغط «تنزيل ملف WadePro.apk الآن».', 'ok');

    if (navigator.canShare && typeof File !== 'undefined') {
      try {
        const testFile = new File([readyBlob], 'WadePro.apk', { type: 'application/vnd.android.package-archive' });
        if (navigator.canShare({ files: [testFile] })) {
          const shareBtn = document.getElementById('shareBtn');
          shareBtn.classList.remove('hidden');
          shareBtn.onclick = async () => {
            try {
              await navigator.share({ title: 'WadePro.apk', files: [testFile] });
            } catch (e) {}
          };
        }
      } catch (e) {}
    }
  } catch (e) {
    setStatus('حدث خطأ أثناء تجميع الملف: ' + (e && e.message ? e.message : e), 'err');
  }
}

document.getElementById('partsInput').addEventListener('change', async (ev) => {
  const files = Array.from(ev.target.files || []);
  if (files.length < EXPECTED_PARTS) {
    setStatus('تم اختيار ' + files.length + ' ملف فقط من أصل ' + EXPECTED_PARTS + '. يرجى تحديد جميع الملفات داخل مجلد apk_parts.', 'err');
    return;
  }
  setStatus('جاري قراءة ' + files.length + ' ملفات...', 'warn');
  const map = {};
  for (const f of files) {
    const numMatch = f.name.match(/(\d+)/);
    if (!numMatch) continue;
    const idx = parseInt(numMatch[1], 10);
    const text = await f.text();
    const start = text.indexOf('"');
    const end = text.lastIndexOf('"');
    if (start !== -1 && end > start) {
      map[idx] = text.substring(start + 1, end);
    }
  }
  buildApkFromMap(map);
});

window.addEventListener('load', () => {
  const loadedCount = window.APK_PARTS ? Object.keys(window.APK_PARTS).length : 0;
  if (loadedCount === EXPECTED_PARTS) {
    buildApkFromMap(window.APK_PARTS);
  } else {
    document.getElementById('subtitle').textContent = 'اختر ملفات مجلد apk_parts لاستخراج التطبيق على هاتفك:';
    document.getElementById('pickerSection').classList.remove('hidden');
    setStatus('لم يتمكن المتصفح من قراءة مجلد apk_parts تلقائياً بسبب قيود أندرويد (Loaded: ' + loadedCount + '/' + EXPECTED_PARTS + '). استخدم الزر الأزرق أعلاه.', 'warn');
  }
});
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

val launcherIconSrc = layout.projectDirectory.file("src/main/res/mipmap-xxxhdpi/ic_launcher.png").asFile
val docsDir = rootProject.layout.projectDirectory.dir("docs").asFile

tasks.register("generatePwaIcons") {
  val srcFile = launcherIconSrc
  val outDir = docsDir
  doLast {
    require(srcFile.exists()) { "Launcher icon not found at ${srcFile.absolutePath}" }
    outDir.mkdirs()
    val original = ImageIO.read(srcFile)
    listOf(192, 512).forEach { size ->
      val resized = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
      val g = resized.createGraphics()
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
      g.drawImage(original, 0, 0, size, size, null)
      g.dispose()
      val outFile = outDir.resolve("icon-$size.png")
      ImageIO.write(resized, "png", outFile)
      println("WROTE_PWA_ICON=${outFile.name} (${outFile.length()} bytes)")
    }
  }
}


