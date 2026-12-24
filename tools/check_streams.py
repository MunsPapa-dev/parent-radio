#!/usr/bin/env python3
"""우리집 라디오 스트림 주소 9개가 지금 정상 동작하는지 확인하는 스크립트.

사용법:
    python3 tools/check_streams.py

각 채널의 온에어 API 를 호출해 .m3u8 주소를 받아오고, 그 주소가 HTTP 200 으로
응답하는지 차례대로(1초 간격) 확인합니다. 외부 패키지 필요 없음.
"""

import json
import sys
import time
import urllib.request

UA = (
    "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
)

CHANNELS = [
    ("KBS 제1라디오", "kbs", "21"),
    ("KBS 제2라디오 (해피FM)", "kbs", "22"),
    ("KBS 클래식FM", "kbs", "24"),
    ("KBS 쿨FM", "kbs", "25"),
    ("MBC 표준FM", "mbc", "sfm"),
    ("MBC FM4U", "mbc", "mfm"),
    ("MBC 올댓뮤직", "mbc", "chm"),
    ("SBS 러브FM", "sbs", "lovepc/lovefm"),
    ("SBS 파워FM", "sbs", "powerpc/powerfm"),
]


def fetch(url: str, timeout: int = 20):
    request = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return response.status, response.read().decode("utf-8", errors="replace")


def resolve(kind: str, code: str) -> str:
    if kind == "kbs":
        _, body = fetch(
            f"https://cfpwwwapi.kbs.co.kr/api/v1/landing/live/channel_code/{code}"
        )
        data = json.loads(body)
        return data["channel_item"][0]["service_url"]
    if kind == "mbc":
        _, body = fetch(
            f"https://sminiplay.imbc.com/aacplay.ashx?agent=webapp&channel={code}"
        )
        return body.strip().strip('"').strip("'")
    _, body = fetch(
        f"https://apis.sbs.co.kr/play-api/1.0/livestream/{code}?protocol=hls&ssl=Y"
    )
    return body.strip().strip('"').strip("'")


def main() -> int:
    ok = 0
    for name, kind, code in CHANNELS:
        try:
            stream_url = resolve(kind, code)
            time.sleep(1)
            status, playlist = fetch(stream_url)
            is_hls = playlist.lstrip().startswith("#EXTM3U")
            good = status == 200 and is_hls
            if good:
                ok += 1
            print(f"[{'OK ' if good else 'BAD'}] {name}: HTTP {status}, HLS={is_hls}")
        except Exception as error:  # noqa: BLE001
            print(f"[ERR] {name}: {error}")
        time.sleep(1)
    print(f"\n결과: {ok}/{len(CHANNELS)} 채널 정상")
    return 0 if ok == len(CHANNELS) else 1


if __name__ == "__main__":
    sys.exit(main())
