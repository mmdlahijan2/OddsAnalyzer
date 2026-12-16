# Vorix Android

Independent Android VPN client project. Uses the pinned XTLS/libXray Android AAR (v26.11.9).

The current source is an integration baseline, not a release-ready VPN client. Native TUN inbound configuration, socket protection, connection health monitoring, failover, and device-level validation must pass before publishing an APK as functional.

Build workflow downloads the upstream AAR at a pinned version and produces a debug APK artifact.


## Build pipeline

GitHub Actions workflow: `.github/workflows/vorix-build.yml` (defined on the default branch and restricted to the `Vorix/**` path). It fetches the pinned official libXray v26.11.9 Android AAR and compiles a debug APK.

## Important limitations

The current build is an early development build. The native TUN integration and socket-protection bridge are implemented against libXray's documented API but have not yet been verified on a physical Android device. Automatic public-node discovery, scheduled health checks/failover, and SNI strategy probing are not yet implemented. Do not treat this build as a production VPN until the device-level tests pass.
