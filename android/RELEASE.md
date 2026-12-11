# Android Release

The Android project can build unsigned local release bundles with:

```powershell
./gradlew.bat bundleRelease
```

For a signed Play internal-test bundle, provide signing and Play credentials
through environment variables. Do not commit keystores or service-account JSON.

Required signing variables:

- `HERMES_GO_ANDROID_KEYSTORE_FILE`
- `HERMES_GO_ANDROID_KEYSTORE_PASSWORD`
- `HERMES_GO_ANDROID_KEY_ALIAS`
- `HERMES_GO_ANDROID_KEY_PASSWORD`

The GitHub Actions Android release workflow uses these repository secret names:
`HERMES_GO_ANDROID_KEYSTORE_BASE64`, `HERMES_GO_ANDROID_KEYSTORE_PASSWORD`,
`HERMES_GO_ANDROID_KEY_ALIAS`, and `HERMES_GO_ANDROID_KEY_PASSWORD`. Configure
those names in repository settings before running the workflow; it reads only the
listed variables.

Required Play upload variable:

- `SUPPLY_JSON_KEY`

Fastlane commands:

```powershell
bundle exec fastlane android build_release
bundle exec fastlane android internal
```

`android internal` uploads the release bundle to the Play internal track as a
draft and skips screenshots/images until production-ready assets exist.
