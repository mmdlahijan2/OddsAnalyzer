# Vorix engineering status

This branch now contains an automatic-connection prototype (no manual profile entry).

## Implemented in this iteration
- One-tap Auto UI.
- Fetches public VLESS/Trojan/VMess/Shadowsocks links from Patterniha Free-Configs and Freeport public feeds, with GitHub/jsDelivr mirrors.
- Deduplicates candidate links and attempts candidates in sequence.
- Builds an Android VpnService TUN and starts the bundled libXray engine for each candidate.
- Checks an HTTPS connectivity probe after startup; failed candidates are stopped before the next attempt.
- No advertising SDK or ad placement.

## Not yet equivalent to UAC
- No operator/DPI classification, ECH key resolver, clean-IP racing, parallel batch latency ranking, or UAC's full failover/health architecture yet.
- The current connectivity probe is a basic reachability check, not a full speed/latency ranking.
- A successful Android build does not prove that libXray's TUN integration works on a physical device. Device-level validation is still required.
- The source feeds are public third-party community feeds; availability and safety are not guaranteed.

## Licensing
Vorix currently uses the official libXray AAR. Do not copy UAC implementation code without complying with its AGPL-3.0 obligations and third-party notices.
