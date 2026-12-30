# DiPlay

DiPlay connects an iPhone to a head unit for CarPlay. The head unit decodes the video sent by the iPhone.

## Language

**HEVC preference**:
The driver's choice about using HEVC for CarPlay video. It remains in effect across connections even when a session uses H.264.

**Automatic HEVC**:
The default **HEVC preference** for a head unit with no saved choice. It requests HEVC only when the head unit reports **HEVC hardware support**.

**HEVC hardware support**:
The head unit reports a hardware decoder for HEVC. Playback can still fail for a particular video stream.

**H.264 fallback**:
The use of H.264 for CarPlay video when HEVC is unavailable or decoding fails. It leaves the **HEVC preference** unchanged.

**CarPlay connection**:
One period of CarPlay use, including automatic reconnections after an interruption. A new connection begins when the previous period ends and the driver or head unit starts CarPlay again.
