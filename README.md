# HideSim

LSPosed modern libxposed API 102 module: independent logical SIM slot 1/2 switches for apps selected in LSPosed scope. There is no internal package allowlist. TikTok remains the recommended scope. Covers common TelephonyManager, SubscriptionManager and Java telephony property calls. Restart selected apps after changing switches. Does not modify device radio or subscriptions. Native/direct Binder queries are not covered. Avoid selecting core system processes because they may affect other apps. Requires a framework supporting API 102 and Remote Preferences. Old slot preferences are migrated when the app connects to LSPosed. Covers Java telephony sysprop accessors, not native/direct Binder reads. Starting from v1.2.1, published builds must use the permanent HideSim signing certificate. The private key is not stored in the public repository.

## Release signing

CI exports an aligned unsigned APK and apksigner.jar for private signing outside GitHub. Never commit or publish the signing private key or password. Verify every signed APK against the permanent certificate SHA-256:

`c69053e42fd5872cff3dfb67b60bc6623f7bd59caff978b7802264a5e4cb7d52`

The first permanently signed installation may require removing older debug-signed versions.
