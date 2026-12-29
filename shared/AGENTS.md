# AirPlay session callbacks

When adding a default method to `AirPlaySessionListener`, explicitly forward it in
`CarPlayVpnService.handleAccepted` when the controller needs the event. An incremental
debug build retained a delegated listener without the new forwarding method. The
session logged RTT windows, but the default method did nothing and no channel history
was saved. Exercise the listener from a real accepted session in
`VideoResourceListenerRelayTest` and verify receipt beyond the service wrapper.
