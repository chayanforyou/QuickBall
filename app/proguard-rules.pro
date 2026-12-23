# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

-keepattributes Signature
-keepattributes Exceptions
-keepattributes *Annotation*

# RxJava + RxAndroid
-keep class io.reactivex.** { *; }
-keep class io.reactivex.android.** { *; }

# Doki + Markwon
-keep class dev.doubledot.doki.** { *; }
-keep class ru.noties.markwon.** { *; }
-keep class ru.noties.markwon.image.** { *; }

# Shizuku starts this class by its name
-keep class io.github.chayanforyou.quickball.shizuku.ShellService { *; }

# Gson & Domain Models
-keep class com.google.gson.** { *; }
-keep class io.github.chayanforyou.quickball.domain.models.** { *; }
-keepclassmembers class io.github.chayanforyou.quickball.domain.models.** { *; }
-keepclassmembers enum io.github.chayanforyou.quickball.domain.models.** { *; }

