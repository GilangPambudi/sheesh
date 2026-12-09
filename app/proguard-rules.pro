-keep class dev.pambudi.sheesh.widget.MonthlySyncWorker { *; }
-keep class dev.pambudi.sheesh.widget.PrayerWidgetProvider { *; }
-keep class dev.pambudi.sheesh.notification.PrayerNotificationReceiver { *; }
-keep enum dev.pambudi.sheesh.data.** { *; }
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
