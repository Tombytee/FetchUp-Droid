# Easy Signing Setup (Beginner Guide — Hinglish)

> ⚠️ **Important Security Note:**
> `Tombytee/FetchUp-Droid` ek **public** GitHub repository hai. Agar main asli `.jks` keystore ya passwords directly repo mein commit karta, toh folder delete karne ke baad bhi woh Git history mein hamesha ke liye public rehte (koi bhi fake FetchUp APK sign kar sakta tha).
>
> Isliye maine yeh **1-click local setup folder** banaya hai. Kaam hone ke baad aap is `SIGNING_SETUP_TEMP` folder ko repo se delete kar sakte ho!

---

## Option 1: Sabse Aasaan (Windows — 1 Click!)

1. Is folder ko apne PC par rakho (repo download/clone karke ya sirf `START_SIGNING_SETUP.bat` aur `setup-signing.ps1` save karke).
2. **`START_SIGNING_SETUP.bat`** par **double-click** karo.
3. Script automatically aapke Desktop par **`FetchUp-Signing-Keys`** folder banayegi aur khol degi. Usmein ye **4 copy-paste `.txt` files** ready milengi:
   - `KEY_ALIAS.txt`
   - `KEY_PASSWORD.txt`
   - `KEYSTORE_BASE64.txt`
   - `KEYSTORE_PASSWORD.txt`
   - `fetchup-release.jks` *(ise safe backup rakhna — GitHub par upload mat karna)*
4. Browser mein jao:
   **https://github.com/Tombytee/FetchUp-Droid/settings/secrets/actions**
5. **New repository secret** click karo aur exact in **4 names** se copy-paste kar do (bilkul aapke screenshot jaisa):
   - Secret Name: `KEY_ALIAS` → Value: `KEY_ALIAS.txt` ka text
   - Secret Name: `KEY_PASSWORD` → Value: `KEY_PASSWORD.txt` ka text
   - Secret Name: `KEYSTORE_BASE64` → Value: `KEYSTORE_BASE64.txt` ka text
   - Secret Name: `KEYSTORE_PASSWORD` → Value: `KEYSTORE_PASSWORD.txt` ka text
6. Done! Ab GitHub Actions mein naya release chalao (ya tag `v1.2.0` push karo):
   - Repo → **Actions** → **Build, Sign & Release FetchUp** → **Run workflow** → `version_name`: `1.2.0`, `publish_release`: `true`.
7. **Is `SIGNING_SETUP_TEMP` folder ko repo se delete kar dena!**

---

## Option 2: Mac / Linux

Terminal mein chalao:
```bash
chmod +x SIGNING_SETUP_TEMP/setup-signing.sh
./SIGNING_SETUP_TEMP/setup-signing.sh
```
Yeh bhi Desktop par `FetchUp-Signing-Keys/` folder mein wahi 4 `.txt` files bana dega.

---

## Option 3: Agar Aap Apni Doosri App (`FetchUp-Android`) Ki Same Key Use Karna Chahte Ho

Agar aapke paas already `FetchUp-Android` ka backup (`fetchup-release.jks` aur passwords) hai, toh aap wahi 4 values directly paste kar sakte ho:
https://github.com/Tombytee/FetchUp-Droid/settings/secrets/actions

---

## Update Conflict Fix (Ek Important Baat)

Kyunki pehle wale `v1.0.0` aur `v1.1.0` debug keys se bane the, secrets add karne ke baad **pehle wale permanent-signed release (`v1.2.0`)** ko **sirf ek baar** clean install karna hoga (purana debug app uninstall karke).

Uske baad **v1.2.0 → v1.2.1 → v1.3.0 → ...** saare in-app updates bina uninstall kiye aur bina data lose kiye smoothly install honge!
