# Screenshot Remote

## 1. PC app (Python)
    cd pc-app
    pip install -r requirements.txt
    python server.py 1234        # 1234 = your PIN
It prints an address like `192.168.1.20:8765`.
If Windows asks, allow Python through the firewall (Private networks).

## 2. Android app (built by GitHub Actions, no Android Studio needed)
1. Create a new GitHub repo and upload the *contents* of this folder to it
   (`.github`, `android-app`, `pc-app`, ... must be at the repo root).
2. Open the repo's **Actions** tab. The "Build Android APK" workflow runs on every push
   (or click **Run workflow**).
3. When it finishes (about 3-5 min), open the run and download `screenshot-remote-apk` from **Artifacts**.
4. Unzip it, copy `app-debug.apk` to your phone and install it
   (allow "Install unknown apps" when asked).
5. Phone and PC on the same Wi-Fi, enter the PC address and PIN, tap **Take screenshot**.
"# pc-shots" 
