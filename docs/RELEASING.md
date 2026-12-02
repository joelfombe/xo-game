# Releasing

The version comes from the latest `vMAJOR.MINOR.PATCH` git tag:

- On the tagged commit, the version is the tag without the `v` (`v0.2.0` → `0.2.0`).
- On later commits it becomes `0.2.0-dev.N`, where N is the number of commits since the tag.
- The Android `versionCode` is `major * 10000 + minor * 100 + patch` (`0.2.0` → 200).
- `-Pxo.version=1.2.3` overrides it for a local build.

## Publishing a version

1. Merge the release work into `master`.
2. Tag and push:

   ```bash
   git checkout master && git pull
   git tag v0.2.0
   git push origin v0.2.0
   ```

3. The `Release` workflow builds the signed APK and the production web app and creates the GitHub release with both files. Versions below 1.0.0 are marked as pre-release. Edit the generated notes on GitHub if needed.

## Signing secrets (one-time setup)

The workflow signs the APK with the same keystore as local release builds. Add these repository secrets; `gh secret set` asks for each value without echoing it:

```bash
base64 -w0 ~/.android-keys/xo-release.jks | gh secret set XO_KEYSTORE_BASE64
gh secret set XO_KEYSTORE_PASSWORD
gh secret set XO_KEY_ALIAS
gh secret set XO_KEY_PASSWORD
```

Keep a backup of the keystore and its passwords outside this computer. Without them, installed apps cannot be updated.
