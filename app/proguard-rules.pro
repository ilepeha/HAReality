# ARCore and Media3 are consumed through their public SDKs. Keep authored model
# names readable for crash reports and future content-schema diagnostics.
-keep class com.heritage.core.model.** { *; }

# Google Maps SDK (tiles, model objects, and Play services glue).
-keep class com.google.android.gms.maps.** { *; }
-keep interface com.google.android.gms.maps.** { *; }
