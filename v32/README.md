# Twitch 32.2.0 Docker build

Place the unmodified Twitch 32.2.0 split APK bundle at the repository root as
`twitch.zip`. The base APK must report versionCode `3202006`. Build from the
repository root with Docker Desktop running Linux containers:

```powershell
docker build --progress=plain --output "type=local,dest=./dist" .
```

The build exports `dist/bttv-32.2.0.apk`. It checks Twitch's signing
certificate, applies version-specific smali and Hermes hooks, compiles the BTTV
Java code, merges the split APKs, signs the result, and verifies its package
name and version metadata. All build tools run in Docker.

The 32.2.0 hook map is in `apply_hooks_32_2.py`. It includes the new WebSocket,
React Native text, native chat, settings, and inline emote call sites. The
Hermes timestamp patch targets `ChatMessageRowComponent` function 21528.

The builder uses a local debug signing key. Android may reject an in-place
update of an APK signed with another key. This APK has been checked through
repackaging and signing; chat behavior still requires a device run to verify.
