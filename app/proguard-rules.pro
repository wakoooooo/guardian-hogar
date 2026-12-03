# HiveMQ MQTT client (Netty / RxJava / Dagger)
-keep class com.hivemq.client.** { *; }
-dontwarn com.hivemq.client.**
-keepclassmembernames class io.netty.** { *; }
-dontwarn io.netty.**
-dontwarn org.jctools.**
-dontwarn reactor.blockhound.**
-dontwarn com.aayushatharva.brotli4j.**
-dontwarn com.github.luben.zstd.**
-dontwarn com.jcraft.jzlib.**
-dontwarn org.apache.log4j.**
-dontwarn org.apache.logging.log4j.**
-dontwarn org.slf4j.**
-dontwarn javax.annotation.**
# Modelos de Firestore
-keep class cl.inacap.guardianhogar.data.** { *; }
# Credential Manager
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
