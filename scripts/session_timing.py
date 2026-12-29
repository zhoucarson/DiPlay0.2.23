"""Summarize one DiPlay session log without printing raw messages or identifiers."""

import argparse
import re
from pathlib import Path


STAMP = re.compile(r"^(\d\d):(\d\d):(\d\d)\.(\d{3})\s+(.+)")
START = re.compile(r"\bstart transport=(WIRELESS|WIRED)\b")
STAGES = {
    "wireless bring-up generation=": "wireless",
    "wireless Bonjour services started": "bonjour",
    "wireless RFCOMM connected": "rfcomm",
    "wireless iAP2 CSM channel opened": "iap2",
    "iap2 authentication accepted": "authenticated",
    "iap2 tx=0x5703 ": "wifi_config",
    "iap2 tx=0x4301 carplay-start-session": "start_request",
    "wireless endpoint ": "endpoint",
    "wired opening iPhone USB data paths": "usb",
    "wired USBMUX host opened": "usbmux",
    "wired iAP2 CSM channel opened": "iap2",
    "wired VPN/NCM transport attach result=started": "ncm",
    "AirPlay session active": "active",
    "Main video first frame rendered": "first_frame",
    "wireless startup recovery stopped": "retry_stopped",
}
WIRELESS = re.compile(
    r"wireless startup elapsedMs=(\d+) authenticated=(true|false) wifiConfigs=(\d+) "
    r"startRequests=(\d+) tcpAccepted=(\d+) sessionActive=(true|false) "
    r"waitingFor=\w+ startRequestAgeMs=(\d+|none) firstTcpAfterStartMs=(\d+|none)"
)
VIDEO = re.compile(
    r"video stats rx=([\d.,٫]+)fps shown=([\d.,٫]+)fps maxGap=(\d+)ms "
    r"kbps=\d+ recoveries=(\d+) touch2frame avg=(-?\d+)ms max=(\d+)ms n=(\d+) touchSendMax=(\d+)ms"
)


def events(lines):
    # Controller and UI records have separate writers. Order by capture time.
    day = 86_400_000
    latest = None
    for line in lines:
        match = STAMP.match(line.lstrip("\ufeff"))
        if not match:
            continue
        h, m, s, ms = map(int, match.groups()[:4])
        t = ((h * 60 + m) * 60 + s) * 1000 + ms
        if latest is not None:
            t += ((latest - t + day // 2) // day) * day
        latest = t if latest is None else max(t, latest)
        yield t, match[5]


def summary(lines):
    attempt = 0
    start = retry = None
    for t, message in sorted(events(lines), key=lambda event: event[0]):
        if match := START.search(message):
            attempt += 1
            start = t
            yield f"attempt={attempt} transport={match[1]}"
        elif "retrying in " in message and "startupRetries=" in message:
            if retry is None:
                retry = t
            yield f"attempt={attempt} retry_scheduled"
            start = None
        elif match := WIRELESS.search(message):
            age, auth, configs, requests, tcp, active, request_age, first_tcp = match.groups()
            yield (f"attempt={attempt} wireless_ms={age} authenticated={auth} configs={configs} "
                   f"requests={requests} tcp={tcp} active={active} "
                   f"request_age_ms={request_age} request_to_tcp_ms={first_tcp}")
        elif match := VIDEO.search(message):
            rx, shown, gap, recoveries, avg, peak, count, send = match.groups()
            yield (f"attempt={attempt} rx_fps={rx} shown_fps={shown} max_gap_ms={gap} "
                   f"recoveries={recoveries} n={count} touch_avg_ms={avg} "
                   f"touch_max_ms={peak} send_max_ms={send}" + video_details(message[match.end():]))
        else:
            for marker, stage in STAGES.items():
                if marker not in message:
                    continue
                elapsed = t - start if start is not None else "NA"
                row = f"attempt={attempt} stage={stage} elapsed_ms={elapsed}"
                if stage == "first_frame" and retry is not None:
                    row += f" since_retry_ms={t - retry}"
                if stage in ("first_frame", "retry_stopped"):
                    retry = start = None
                yield row
                break


def video_details(tail):
    fields = re.findall(r"\b(p50|p90|late|delay|shownGap|bunched|touchSenderGap|touchReceiveGap)=(\d+(?:ms)?)\b", tail)
    details = "".join(f" {key}={value}" for key, value in fields)
    if lag := re.search(r"senderLag min=(\d+)ms max=(\d+)ms", tail):
        details += f" sender_min_ms={lag[1]} sender_max_ms={lag[2]}"
    return details


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("log", type=Path)
    with parser.parse_args().log.open(encoding="utf-8-sig") as log:
        rows = list(summary(log))
    if not rows:
        parser.error("No DiPlay timing records found in the timestamped session log")
    print(*rows, sep="\n")
