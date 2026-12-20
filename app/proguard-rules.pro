# Firebase and AndroidX publish their required consumer rules. Keep only the
# JavascriptInterface methods, which are called reflectively by WebView.
-keepclassmembers class com.ncb.savings.MainActivity$Bridge {
    @android.webkit.JavascriptInterface <methods>;
}
