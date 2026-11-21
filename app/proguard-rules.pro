# El módulo entra por reflexión: LSPosed instancia HookEntry desde xposed_init,
# y Settings escribe los campos de GlassParams por nombre. Se conserva entero.
-keep class com.maciasdxv.igglass.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# La API de Xposed la pone LSPosed en tiempo de ejecución (compileOnly).
-dontwarn de.robv.android.xposed.**
