package mihon.app.shizuku;

interface IShellInterface {
    void install(in AssetFileDescriptor apk, in IntentSender intentSender) = 1;

    String getSystemSetting(String name) = 2;

    void putSystemSetting(String name, String value) = 3;

    String overrideSystemSetting(String name, String value, IBinder client) = 4;

    void restoreSystemSetting(String name, String fallback) = 5;

    void destroy() = 16777114;
}
