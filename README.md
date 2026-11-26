# HideSim

LSPosed legacy module: independent logical SIM slot 1/2 switches for apps selected in LSPosed scope. There is no internal package allowlist. TikTok remains the recommended scope. Covers common TelephonyManager, SubscriptionManager and Java telephony property calls. Restart selected apps after changing switches. Does not modify device radio or subscriptions. Native/direct Binder queries are not covered. Avoid selecting core system processes because they may affect other apps. Requires LSPosed shared preferences support. Debug signing is provisional.
