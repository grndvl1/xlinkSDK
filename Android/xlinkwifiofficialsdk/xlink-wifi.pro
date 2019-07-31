#-injars bin\xlink-wifi-official-sdk.jar
#-outjars ge-wifi-sdk.jar

#-libraryjars 'E:\WorkGroup\Android\android-sdk\platforms\android-16\android.jar'

-printmapping mapping.txt
-keepattributes Exceptions,InnerClasses,Signature,Deprecated,SourceFile,LineNumberTable,EnclosingMethod
-renamesourcefileattribute SourceFile


-keep public class * extends android.app.Service

-keep public class io.xlink.wifi.sdk.XDevice {
    public <methods>;
}

-keep public class io.xlink.wifi.sdk.bean.DataPoint {
    public <methods>;
}

-keep public class io.xlink.wifi.sdk.XlinkAgent {
    public <methods>;
}

-keep public class io.xlink.wifi.sdk.bean.EventNotify {
    public <methods>;
    public <fields>;
}

-keep public class io.xlink.wifi.sdk.listener.** { *; }

-keep public class io.xlink.wifi.sdk.util.MyLog {
    public <methods>;
}

-keep public class io.xlink.wifi.sdk.XlinkCode {
    public private protected <fields>;
    public private protected <methods>;
}

-keepattributes *Annotation*
-keep class * extends java.lang.annotation.Annotation { *; }