# Keep Kotlinx Serialization & Firestore models intact
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class com.example.model.** { *; }
