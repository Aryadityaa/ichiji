# Local release signing

Use JDK 25 and the project's Android SDK. Keep the private key outside the repository and preserve a secure copy of the keystore and its password. Builds signed with the same key can update a sideloaded installation. For Play distribution, retain the upload key and configure Play App Signing in the publishing account. [Android app signing](https://developer.android.com/studio/publish/app-signing)

1. Create a local signing directory outside the checkout. On Windows, for example, create `%LOCALAPPDATA%/Ichiji/signing`.
2. Generate a key once with JDK's `keytool`. Let it prompt for the password. For PKCS12, use the same password for the key and store.

   ```powershell
   keytool -genkeypair -keystore "$env:LOCALAPPDATA/Ichiji/signing/ichiji-release.p12" -storetype PKCS12 -alias ichiji -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Ichiji"
   ```

3. Create the ignored `keystore.properties` in the project root. Enter the real local path and passwords in the file. Use forward slashes in Windows paths and Java properties escaping for any literal backslashes.

   ```properties
   storeFile=C:/path/to/private/ichiji-release.p12
   storePassword=YOUR_LOCAL_STORE_PASSWORD
   keyAlias=ichiji
   keyPassword=YOUR_LOCAL_KEY_PASSWORD
   ```

4. Run `./gradlew assembleRelease bundleRelease` or `./gradlew.bat assembleRelease bundleRelease` on Windows. Without the properties file the release build is unsigned. Verify the APK with `apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk` and the bundle with `jarsigner -verify app/build/outputs/bundle/release/app-release.aab`.

The sideloadable APK is at `app/build/outputs/apk/release/app-release.apk`. The Play upload artifact is at `app/build/outputs/bundle/release/app-release.aab`. Keep the accompanying `app/build/outputs/mapping/release/mapping.txt` with the artifacts to decode release stack traces. Before switching from an APK signed with a different key, export progress. Android requires uninstalling the differently signed copy before installation. Backups cover study progress and omit preferences and bookmarks. See the [release smoke test](TESTING.md#iteration-8-release-checks).
