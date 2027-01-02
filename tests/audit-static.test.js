"use strict";

const assert = require("node:assert");
const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..");
const read = (relativePath) => fs.readFileSync(path.join(root, relativePath), "utf8");

let passed = 0;
let failed = 0;

function test(name, fn) {
    try {
        fn();
        passed += 1;
        console.log(`PASS ${name}`);
    } catch (error) {
        failed += 1;
        console.error(`FAIL ${name}`);
        console.error(error instanceof Error ? error.message : String(error));
    }
}

test("Gradle wrapper uses a pinned Gradle 8.9 distribution", () => {
    const wrapper = read("gradle/wrapper/gradle-wrapper.properties");
    assert.match(wrapper, /gradle-8\.9-bin\.zip/);
    assert.match(wrapper, /validateDistributionUrl=true/);
});

test("Android SDK target and Java toolchain are aligned", () => {
    const app = read("app/build.gradle.kts");
    assert.match(app, /compileSdk\s*=\s*35/);
    assert.match(app, /minSdk\s*=\s*26/);
    assert.match(app, /targetSdk\s*=\s*35/);
    assert.match(app, /(?:jvmToolchain\(17\)|jvmTarget\s*=\s*"17")/);
});

test("Launcher manifest requires notification listener binding", () => {
    const manifest = read("app/src/main/AndroidManifest.xml");
    assert.match(manifest, /BIND_NOTIFICATION_LISTENER_SERVICE/);
    assert.match(manifest, /android:allowBackup="false"/);
    assert.match(manifest, /android:fullBackupContent="false"/);
    assert.match(manifest, /android:dataExtractionRules="@xml\/data_extraction_rules"/);
});

test("Debug and release build types are present", () => {
    const app = read("app/build.gradle.kts");
    assert.match(app, /buildTypes\s*\{/);
    assert.match(app, /isMinifyEnabled\s*=\s*true/);
    assert.match(app, /isShrinkResources\s*=\s*true/);
});

test("All Apps category filtering is implemented in list mode", () => {
    const source = read("app/src/main/java/com/vickysegu/slid3/ui/screens/AllAppsScreen.kt");
    assert.match(source, /val passesCategory = activeCat == "SEMUA" \|\| q\.isNotEmpty\(\) \|\| app\.category == activeCat/);
    assert.match(source, /LazyRow\([\s\S]*?items\(listCategories, key = \{ "list_category_\$it" \}\)/);
});

test("Home clock refreshes through a clock tick", () => {
    const source = read("app/src/main/java/com/vickysegu/slid3/ui/screens/HomeScreen.kt");
    assert.match(source, /var nowMs by remember \{ mutableLongStateOf\(System\.currentTimeMillis\(\)\) \}/);
    assert.match(source, /nowMs = System\.currentTimeMillis\(\)[\s\S]*?delay\(1000L\)/);
});

test("Portfolio URL is consistent and valid", () => {
    const main = read("app/src/main/java/com/vickysegu/slid3/MainActivity.kt");
    const visuals = read("app/src/main/java/com/vickysegu/slid3/ui/components/Slid3Visuals.kt");
    assert.match(main, /https:\/\/vickysegu\.github\.io/);
    assert.match(visuals, /vickysegu\.github\.io/);
    assert.doesNotMatch(main + visuals, /vickyegu\.github\.io/);
});

test("Notification service uses safe-run-catches around OS callbacks", () => {
    const source = read("app/src/main/java/com/vickysegu/slid3/service/Slid3NotificationListenerService.kt");
    assert.match(source, /activeNotifications/);
    assert.match(source, /runCatching/);
});

test("No plaintext credential fields or secret assignments are present", () => {
    const files = [
        "app/src/main/java/com/vickysegu/slid3/MainActivity.kt",
        "app/src/main/java/com/vickysegu/slid3/data/LauncherPreferences.kt",
        "app/src/main/java/com/vickysegu/slid3/service/Slid3NotificationListenerService.kt",
        "app/build.gradle.kts",
        "gradle.properties"
    ];
    for (const file of files) {
        const source = read(file);
        assert.doesNotMatch(source, /(api[_-]?key\s*=|client[_-]?secret\s*=|password\s*=)/i);
    }
});

test("Backup data is disabled and data extraction rules exclude app data", () => {
    const manifest = read("app/src/main/AndroidManifest.xml");
    const rules = read("app/src/main/res/xml/data_extraction_rules.xml");
    assert.match(manifest, /android:allowBackup="false"/);
    assert.match(rules, /<exclude domain="sharedpref" path="\.\" \/?>/);
});

test("Imported demo category labels are HTML-escaped before rendering", () => {
    const source = read("demo/slid3_launcher_prototype.html");
    const helper = source.match(/    function escapeHTML\(value\) \{[\s\S]*?^    \}/m);
    assert.ok(helper, "HTML escaping helper is missing");

    const escapeHTML = new Function(`${helper[0]}; return escapeHTML;`)();
    assert.equal(
        escapeHTML(`<img src=x onerror="alert(1)"> & 'category'`),
        "&lt;img src=x onerror=&quot;alert(1)&quot;&gt; &amp; &#39;category&#39;"
    );
    assert.match(source, /data-cat-filter="\$\{escapeHTML\(cm\.name\)\}"/);
    assert.match(source, /title="\$\{escapeHTML\(cm\.name\)\}"/);
    assert.match(source, /data-set-cat="\$\{escapeHTML\(c\)\}"/);
    assert.match(source, /value="\$\{escapeHTML\(cm\.name\)\}"/);
    assert.match(source, /\$\{escapeHTML\(state\.catFilter\)\}/);
    assert.doesNotMatch(source, /data-cat-filter="\$\{cm\.name\}"/);
    assert.doesNotMatch(source, /title="\$\{cm\.name\}"/);
});

console.log(`\nStatic audit summary: ${passed} passed, ${failed} failed`);
process.exitCode = failed > 0 ? 1 : 0;