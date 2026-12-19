# UangKu Dev (local) R8 keep rules.
# ML Kit bundled text recognition uses reflection/JNI; its consumer rules
# cover most, these are belt-and-braces for the OCR path.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_text.** { *; }
-keep class com.google.android.gms.vision.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
# App entry points referenced from manifest / RemoteViews / receivers.
-keep class tech.minaverse.uangku.MainActivity { *; }
-keep class tech.minaverse.uangku.UangKuWidgetProvider { *; }
-keep class tech.minaverse.uangku.ReminderReceiver { *; }
-keep class tech.minaverse.uangku.BootReceiver { *; }
