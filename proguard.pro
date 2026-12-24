# ProGuard : obfuscation de tawkit.jar (tâche C12).
# On brouille uniquement NOTRE code (com.tawkit). Les bibliothèques (Gson, JLayer, mp3spi)
# restent intactes : elles sont lues par réflexion ou par META-INF/services, ce que
# l'obfuscation casserait.

# Entrée : le jar fusionné et NON signé (une signature serait invalide après modification).
-injars target/tawkit.jar(!META-INF/*.SF;!META-INF/*.DSA;!META-INF/*.RSA)
-outjars target/tawkit-obf.jar

# Bibliothèques Java lues par ProGuard sans jamais être modifiées.
-libraryjars <java.home>/jmods/java.base.jmod(!**.jar;!module-info.class)
-libraryjars <java.home>/jmods/java.desktop.jmod(!**.jar;!module-info.class)
-libraryjars <java.home>/jmods/java.net.http.jmod(!**.jar;!module-info.class)
-libraryjars <java.home>/jmods/java.logging.jmod(!**.jar;!module-info.class)

# Premier essai prudent : on renomme, on ne retire ni n'optimise rien.
-dontshrink
-dontoptimize

# La classe lancée par « java -jar tawkit.jar » garde son nom.
-keep public class com.tawkit.Main {
    public static void main(java.lang.String[]);
}

# Bibliothèques : gardées entières, sans renommage.
-keep class com.google.gson.** { *; }
-keep class javazoom.** { *; }
-keep class org.tritonus.** { *; }
-dontwarn com.google.gson.**
-dontwarn javazoom.**
-dontwarn org.tritonus.**
-dontwarn javax.annotation.**
-dontwarn sun.misc.Unsafe

# Les « record » (Event, Theme, WeatherDay...) : leurs champs gardent leur nom.
-keepclassmembers class * extends java.lang.Record { *; }

# Les énumérations (EventType) : méthodes values() et valueOf() conservées.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Attributs nécessaires au bon fonctionnement (records, lambdas, classes internes).
-keepattributes Record,Signature,InnerClasses,EnclosingMethod,*Annotation*

# Messages d'erreur : numéros de ligne gardés, nom des fichiers source masqué.
-keepattributes LineNumberTable
-renamesourcefileattribute SourceFile

# Table de correspondance (ancien nom -> nouveau nom), pour relire un message d'erreur.
# À GARDER PRIVÉE : ne pas livrer avec l'application.
-printmapping target/proguard-mapping.txt

-dontnote