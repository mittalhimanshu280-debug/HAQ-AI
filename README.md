# HAQ AI — Aapke haq, ab aapke haath mein.

## Phase 1: Android app (yeh project)
Kotlin + Jetpack Compose. Free tools: Android Studio.

### Kaise chalayein
1. Android Studio (Koala ya naya) install karein: https://developer.android.com/studio
2. File > Open > is `HAQ-AI` folder ko chunein
3. Gradle sync hone dein (internet chahiye, pehli baar 5-10 min)
4. Phone (USB debugging ON) ya Emulator chunke ▶ Run dabayein

### Abhi kya-kya hai
- Home screen: naam, tagline, 5 feature cards
- Hindi / English toggle (upar right)
- Voice screen: mic dabao, Hindi (hi-IN) mein bolo, text aa jayega
- Baaki features ke placeholder screens (kis Phase mein aayenge likha hai)

### Aage ke Phases
2 AI connect (Gemini free tier) | 3 Bill & warranty | 4 Complaint generator
5 Login + saved cases (Firebase free) | 6 Testing & launch

## Bina Android Studio ke APK (free, GitHub se)
1. github.com par free account banao, naya repo banao, is folder ki saari files upload karo
2. Repo > Actions > "Build APK" > Run workflow
3. 5-8 min baad run kholo > Artifacts > HAQ-AI-debug-apk download karo
4. Zip extract karke app-debug.apk phone mein install karo (Unknown sources allow karna hoga)
