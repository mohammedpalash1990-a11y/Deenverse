#!/usr/bin/env python3
"""4.6: remove REQUEST_INSTALL_PACKAGES; update click opens browser (counter link),
user installs manually. Idempotent."""
import json, re, shutil
from pathlib import Path

APP = Path.home()/"workspace/deenverse-app"
AND = Path.home()/"workspace/deenverse-android"
ASSETS = AND/"app/src/main/assets/www"

def sub(path, pairs):
    s = path.read_text(encoding="utf-8")
    for a,b in pairs:
        s = s.replace(a,b)
    path.write_text(s, encoding="utf-8")
    return s

# --- Manifest: version 4.6/37, drop install permission ---
man = AND/"app/src/main/AndroidManifest.xml"
sub(man, [
    ('android:versionCode="36"','android:versionCode="37"'),
    ('android:versionName="4.5"','android:versionName="4.6"'),
    ('    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />\n',''),
])

# --- MainActivity: downloadUpdate opens browser; drop DownloadManager code ---
java = AND/"app/src/main/java/com/mohammedpalash/deenverse/MainActivity.java"
s = java.read_text(encoding="utf-8")
s = s.replace("import android.app.DownloadManager;\n","")
s = s.replace("import android.content.IntentFilter;\n","")
s = s.replace("import android.database.Cursor;\n","")
s = s.replace("import android.os.Environment;\n","")
s = s.replace("    private long updateDownloadId = -1;\n    private BroadcastReceiver updateReceiver;\n","")
s = s.replace("public int getVersionCode() { return 36; }","public int getVersionCode() { return 37; }")
s = s.replace('public String getVersionName() { return "4.5"; }','public String getVersionName() { return "4.6"; }')
# Replace downloadUpdate + getUpdateStatus block (up to schedulePrayerAlerts)
start = s.index("        @JavascriptInterface\n        public void downloadUpdate")
end = s.index("        @JavascriptInterface\n        public void schedulePrayerAlerts")
new_block = '''        @JavascriptInterface
        public void downloadUpdate(final String url) {
            // No REQUEST_INSTALL_PACKAGES: open the counter download link in
            // Chrome/browser; the user downloads and installs manually.
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    } catch (Exception ignored) {
                    }
                }
            });
        }

'''
s = s[:start] + new_block + s[end:]
java.write_text(s, encoding="utf-8")

# --- index.html: version constants, popup wording, browser update flow ---
idx = APP/"index.html"
s = idx.read_text(encoding="utf-8")
s = s.replace("const APP_VERSION_CODE=36, APP_VERSION_NAME='4.5';",
              "const APP_VERSION_CODE=37, APP_VERSION_NAME='4.6';")
s = s.replace("<p>নতুন সংস্করণটি এখনই ডাউনলোড করে ইনস্টল করুন — বারবার খুঁজতে হবে না।</p>",
              "<p>আপডেটে চাপলে Chrome/ব্রাউজার খুলবে — সেখান থেকে ডাউনলোড শেষে ফাইলে চাপ দিয়ে নিজে ইনস্টল করুন।</p>")
s = s.replace("now.textContent='⬇ এখন আপডেট করুন';",
              "now.textContent='⬇ ব্রাউজারে ডাউনলোড করুন';")
# Replace startUpdateDownload function entirely
if "ব্রাউজার খুলছে — ডাউনলোড শেষ হলে" in s:
    a = b = None
else:
    a = s.index("async function startUpdateDownload(v){")
    b = s.index("async function checkForUpdate(manual){")
new_fn = """async function startUpdateDownload(v){
   const url=v.apkUrl||APK_DOWNLOAD_URL;
   const now=document.getElementById('updNow');
   setUpdProgress(null,'Chrome/ব্রাউজার খুলছে — ডাউনলোড শেষ হলে ফাইলে চাপ দিয়ে নিজে ইনস্টল করুন। Play Protect সতর্কতা দিলে “Install anyway” চাপুন, অ্যাপটা নিরাপদ।');
   now.disabled=false;now.textContent='⬇ আবার ব্রাউজারে খুলুন';
   try{
     if(window.DeenverseNative&&DeenverseNative.downloadUpdate){DeenverseNative.downloadUpdate(url);}
     else{window.open(url,'_blank');}
   }catch(e){location.href=url;}
 }
"""
if a is not None:
    s = s[:a] + new_fn + s[b:]
idx.write_text(s, encoding="utf-8")

# --- download.html wording: update via browser, no in-app install ---
dl = APP/"download.html"
s = dl.read_text(encoding="utf-8")
if "অ্যাপের ভিতরে আপডেট" not in s:
    s = s.replace("<li>ডাউনলোড শেষ হলে ফাইলটিতে চাপ দিয়ে <b>ইনস্টল</b> করুন।</li>",
        "<li>ডাউনলোড শেষ হলে ফাইলটিতে চাপ দিয়ে <b>ইনস্টল</b> করুন। অ্যাপের ভিতরে আপডেট এলে “আপডেট চেক করুন”-এ চাপলেই Chrome/ব্রাউজার খুলবে — সেখান থেকে ডাউনলোড করে একইভাবে নিজে ইনস্টল করুন; অ্যাপ নিজে কিছু ইনস্টল করে না।</li>")
    dl.write_text(s, encoding="utf-8")

# --- version.json (size stamped after APK build; placeholder kept, fixed later) ---
for p in [APP/"version.json"]:
    v = json.loads(p.read_text(encoding="utf-8"))
    v.update(versionCode=37, versionName="4.6",
             notes="আপডেট: অ্যাপ নিজে ইনস্টল করে না — আপডেট চাপলে ব্রাউজার থেকে ডাউনলোড; Play Protect সতর্কতা কমাতে।")
    p.write_text(json.dumps(v, ensure_ascii=False, indent=2)+"\n", encoding="utf-8")

# --- build.sh output name 4.6 (local only; zip copy sanitised separately) ---
sub(AND/"build.sh", [("Deenverse-4.5.apk","Deenverse-4.6.apk")])

# --- sync web files into Android assets ---
for f in ["index.html","download.html","privacy.html","version.json"]:
    shutil.copyfile(APP/f, ASSETS/f)
print("patched 4.6")
