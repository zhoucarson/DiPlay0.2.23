# Preserve existing HEVC choices on upgrade

Older versions saved the HEVC switch when the driver saved unrelated settings, so a stored off value may indicate either the old default or a deliberate choice. Preserve both stored values and apply Automatic HEVC only when no choice exists or the driver selects it. Some upgraded head units will therefore stay on H.264 until their drivers choose Automatic, protecting drivers who disabled HEVC to avoid playback failures.
