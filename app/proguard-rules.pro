# OpenCV JNI resolves callbacks, exception types and Mat fields by name.
# Keep the Java bridge intact while allowing R8 to optimize the rest of the app.
-keep class org.opencv.** { *; }
