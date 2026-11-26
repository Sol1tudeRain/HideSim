# HideSim

LSPosed legacy module: independent logical SIM slot 1/2 switches for apps selected in LSPosed scope. There is no internal package allowlist. TikTok remains the recommended scope. Covers common TelephonyManager, SubscriptionManager and Java telephony property calls. Restart selected apps after changing switches. Does not modify device radio or subscriptions. Native/direct Binder queries are not covered. Avoid selecting core system processes because they may affect other apps. Requires LSPosed shared preferences support. Starting from v1.2.1, published builds must use the permanent HideSim signing certificate. The private key is not stored in the public repository.

## Release signing

Set the repository Actions secret `HIDESIM_SIGNING` to the private JSON signing bundle (base64 PKCS12 keystore and password). Keep a secure offline backup. Never commit the bundle. The build verifies the SHA-256 fingerprint of the release signing certificate before publication:

`c69053e42fd5872cff3dfb67b60bc6623f7bd59caff978b7802264a5e4cb7d52`

After adding the secret, run **Actions → Build HideSim → Run workflow**. Future releases must retain the same key and verification fingerprint. The first permanent-signature installation may require removing older debug-signed versions.
