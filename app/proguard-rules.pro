# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-keepclassmembers class * {
    @androidx.room.ColumnInfo <fields>;
}
-keep class com.hd.notes.widget.** { *; }
