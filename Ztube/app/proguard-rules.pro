# NewPipeExtractor pakai Rhino (mesin JS) yang mereferensikan kelas JDK desktop
# yang tak ada di Android. -dontwarn agar R8 tidak menggagalkan build release.
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn org.mozilla.javascript.tools.**
-keep class org.schabi.newpipe.extractor.** { *; }
-keep class org.mozilla.javascript.** { *; }
