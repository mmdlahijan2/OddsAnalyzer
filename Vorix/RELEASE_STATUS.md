# Vorix release status

This branch is an engineering preview, not a production release.

## Required before a final APK can be delivered

- [ ] Android Gradle build completes successfully with the pinned libXray AAR.
- [ ] APK installs on a physical Android device.
- [ ] Android VPN consent and foreground-service lifecycle work correctly.
- [ ] TUN file descriptor is accepted by libXray and traffic is routed through the tunnel.
- [ ] Socket protection prevents VPN routing loops.
- [ ] DNS, IPv4, IPv6, reconnect, and disconnect behavior are validated.
- [ ] Connection health checks and automatic failover are implemented and tested.
- [ ] Public node import/discovery and SNI strategy selection are implemented and tested.

A successful Gradle build alone does not establish that the VPN works on-device.
