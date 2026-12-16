# Vorix Android

Independent Android VPN client project. Uses the pinned XTLS/libXray Android AAR (v26.11.9).

The current source is an integration baseline, not a release-ready VPN client. Native TUN inbound configuration, socket protection, connection health monitoring, failover, and device-level validation must pass before publishing an APK as functional.

Build workflow downloads the upstream AAR at a pinned version and produces a debug APK artifact.
