# Project-specific R8 rules. Most libraries (Room, Koin, Compose, kotlinx.serialization,
# Coil, Lottie, DataStore) ship their own consumer rules; only add what they miss.

# Keep readable stack traces (map with app/build/outputs/mapping/release/mapping.txt)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# --- Credential Manager / Google Sign-In ---
# The Play Services provider is loaded reflectively by CredentialManager.
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }

# --- Gemini SDK (com.google.ai.client.generativeai) ---
# Its request/response models are serialized internally; stripping them breaks chat at runtime.
-keep class com.google.ai.client.generativeai.common.** { *; }
-keep class com.google.ai.client.generativeai.type.** { *; }

# --- Ktor ---
# Optional JVM-only dependencies referenced by Ktor that don't exist on Android.
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
