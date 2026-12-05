#!/usr/bin/env python3
"""Generate pre-recorded Kiko voice clips from tools/kiko_lines.csv.

POINT 6 deliverable for JagaMata. This script is run MANUALLY by the developer —
never from the app, never from CI. It supports two paid TTS services:

  * ElevenLabs  (env: ELEVENLABS_API_KEY, optional ELEVENLABS_VOICE_ID / --voice-id)
  * Google Cloud TTS (env: GOOGLE_APPLICATION_CREDENTIALS and/or GOOGLE_TTS_API_KEY)

Security rules (hard):
  - API keys ONLY via environment variables / .env loaded at runtime.
  - Never hardcode, never print full keys, never write keys into committed files.
  - Default mode is --dry-run (NO network). --execute is required to bill usage.

Character (document only — do not clone real people):
  Female, child ~8 years old, cheerful/friendly, slightly slow tempo, clear
  articulation. ONE voice for all clips. Use service voice design / stock voices.

Output:
  app/src/main/res/raw/kiko_<id_event>_<n>.ogg  (preferred)
  app/src/main/res/raw/kiko_<id_event>_<n>.mp3  (only if ffmpeg unavailable for ElevenLabs)

Normalization (when ffmpeg is present): mono, loudnorm I=-16 LUFS, 48 kHz Opus.
Keep every clip <= 4 seconds.

Usage:
  python3 tools/generate_kiko_voice.py                  # dry-run plan (default)
  python3 tools/generate_kiko_voice.py --execute --service elevenlabs
  python3 tools/generate_kiko_voice.py --execute --service google
"""

from __future__ import annotations

import argparse
import base64
import csv
import json
import os
import shutil
import subprocess
import sys
import urllib.error
import urllib.request
from dataclasses import dataclass
from pathlib import Path
from typing import List, Optional

# ---------------------------------------------------------------------------
# Paths / constants
# ---------------------------------------------------------------------------

REPO_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_CSV = Path(__file__).resolve().parent / "kiko_lines.csv"
DEFAULT_OUT_DIR = REPO_ROOT / "app" / "src" / "main" / "res" / "raw"

# Recommended TTS settings for Kiko (documented; services differ slightly).
ELEVENLABS_MODEL_ID = "eleven_multilingual_v2"
ELEVENLABS_OUTPUT_FORMAT = "mp3_44100_128"
GOOGLE_VOICE_NAME = "id-ID-Neural2-A"  # female id-ID; prefer Chirp 3 HD if available on account
GOOGLE_SAMPLE_RATE_HZ = 48000
MAX_CLIP_SECONDS = 4.0
LOUDNORM_ARGS = [
    "-af",
    "loudnorm=I=-16:TP=-1.5:LRA=11",
    "-ar",
    "48000",
    "-ac",
    "1",
]

ELEVENLABS_TERMS_URL = "https://elevenlabs.io/terms-of-use"
GOOGLE_TTS_PRICING_URL = "https://cloud.google.com/text-to-speech/pricing"
GOOGLE_TTS_TERMS_URL = "https://cloud.google.com/terms"


# ---------------------------------------------------------------------------
# Data model
# ---------------------------------------------------------------------------


@dataclass
class Line:
    id_event: str
    variasi: int  # 1-based
    teks: str

    @property
    def resource_stem(self) -> str:
        # Android raw resource: kiko_<event>_<n>  (lowercase, a-z0-9_)
        event = "".join(ch if ch.isalnum() else "_" for ch in self.id_event.lower())
        return f"kiko_{event}_{self.variasi}"

    @property
    def chars(self) -> int:
        return len(self.teks)


def load_lines(csv_path: Path) -> List[Line]:
    if not csv_path.is_file():
        raise SystemExit(f"CSV tidak ditemukan: {csv_path}")
    lines: List[Line] = []
    with csv_path.open("r", encoding="utf-8-sig", newline="") as fh:
        reader = csv.DictReader(fh)
        required = {"id_event", "variasi", "teks"}
        if reader.fieldnames is None or not required.issubset(set(reader.fieldnames)):
            raise SystemExit(
                f"Header CSV harus memuat {sorted(required)}, dapat: {reader.fieldnames}"
            )
        for i, row in enumerate(reader, start=2):
            id_event = (row.get("id_event") or "").strip()
            teks = (row.get("teks") or "").strip()
            try:
                variasi = int((row.get("variasi") or "").strip())
            except ValueError:
                raise SystemExit(f"Baris {i}: variasi harus angka, dapat {row.get('variasi')!r}")
            if not id_event or not teks:
                raise SystemExit(f"Baris {i}: id_event/teks kosong")
            if variasi < 1:
                raise SystemExit(f"Baris {i}: variasi harus >= 1")
            lines.append(Line(id_event=id_event, variasi=variasi, teks=teks))
    if not lines:
        raise SystemExit("CSV kosong — tidak ada kalimat untuk digenerate.")
    return lines


def load_dotenv(path: Path) -> None:
    """Minimal .env loader (stdlib-only). Does not override existing env vars."""
    if not path.is_file():
        return
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, _, value = line.partition("=")
        key = key.strip()
        value = value.strip().strip('"').strip("'")
        if key and key not in os.environ:
            os.environ[key] = value


def find_ffmpeg() -> Optional[str]:
    return shutil.which("ffmpeg")


def ffmpeg_available() -> bool:
    return find_ffmpeg() is not None


# ---------------------------------------------------------------------------
# Providers
# ---------------------------------------------------------------------------


def synthesize_elevenlabs(text: str, api_key: str, voice_id: str) -> bytes:
    """Return raw MP3 bytes from ElevenLabs text-to-speech."""
    url = f"https://api.elevenlabs.io/v1/text-to-speech/{voice_id}"
    body = json.dumps(
        {
            "text": text,
            "model_id": ELEVENLABS_MODEL_ID,
            "voice_settings": {
                "stability": 0.5,
                "similarity_boost": 0.75,
                "style": 0.35,
                "use_speaker_boost": True,
            },
        }
    ).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=body,
        method="POST",
        headers={
            "xi-api-key": api_key,
            "Content-Type": "application/json",
            "Accept": "audio/mpeg",
        },
    )
    # output_format is a query param on the same endpoint
    full_url = f"{url}?output_format={ELEVENLABS_OUTPUT_FORMAT}"
    req.full_url = full_url
    with urllib.request.urlopen(req, timeout=60) as resp:
        data = resp.read()
    if not data:
        raise RuntimeError("ElevenLabs mengembalikan audio kosong")
    return data


def synthesize_google_rest_with_voice(text: str, api_key: str, google_voice: str) -> bytes:
    """OGG_OPUS via Google Cloud TTS REST + API key."""
    url = f"https://texttospeech.googleapis.com/v1/text:synthesize?key={api_key}"
    body = json.dumps(
        {
            "input": {"text": text},
            "voice": {
                "languageCode": "id-ID",
                "name": google_voice,
                # Chirp 3 HD preferred when the account has it enabled;
                # --google-voice overrides the default Neural2 name.
            },
            "audioConfig": {
                "audioEncoding": "OGG_OPUS",
                "sampleRateHertz": GOOGLE_SAMPLE_RATE_HZ,
                "pitch": 2.0,  # slightly higher pitch for child-like character
                "speakingRate": 0.92,  # slightly slower for clarity
            },
        }
    ).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=body,
        method="POST",
        headers={"Content-Type": "application/json"},
    )
    with urllib.request.urlopen(req, timeout=60) as resp:
        payload = json.loads(resp.read().decode("utf-8"))
    audio_b64 = payload.get("audioContent")
    if not audio_b64:
        raise RuntimeError(f"Google TTS tidak mengembalikan audioContent: {payload}")
    return base64.b64decode(audio_b64)


def synthesize_google_library(text: str, google_voice: str) -> Optional[bytes]:
    """Prefer google-cloud-texttospeech if installed (uses ADC / JSON key)."""
    try:
        from google.cloud import texttospeech_v1 as tts  # type: ignore
    except Exception:
        return None
    client = tts.TextToSpeechClient()
    synthesis_input = tts.SynthesisInput(text=text)
    voice = tts.VoiceSelectionParams(
        language_code="id-ID",
        name=google_voice,
    )
    audio_config = tts.AudioConfig(
        audio_encoding=tts.AudioEncoding.OGG_OPUS,
        sample_rate_hertz=GOOGLE_SAMPLE_RATE_HZ,
        pitch=2.0,
        speaking_rate=0.92,
    )
    response = client.synthesize_speech(
        input=synthesis_input, voice=voice, audio_config=audio_config
    )
    return response.audio_content


def write_audio(
    line: Line,
    raw: bytes,
    out_dir: Path,
    *,
    source_ext: str,
    prefer_ogg: bool,
) -> Path:
    """Write bytes; convert MP3→OGG via ffmpeg when possible."""
    out_dir.mkdir(parents=True, exist_ok=True)
    if source_ext == "ogg":
        path = out_dir / f"{line.resource_stem}.ogg"
        path.write_bytes(raw)
        return path

    # source is mp3 (ElevenLabs)
    mp3_path = out_dir / f"{line.resource_stem}.mp3"
    mp3_path.write_bytes(raw)

    if not prefer_ogg:
        return mp3_path

    ffmpeg = find_ffmpeg()
    if not ffmpeg:
        print(
            "  [catatan] ffmpeg tidak ditemukan — menyimpan .mp3. "
            "Konversi ke .ogg perlu ffmpeg (lihat README Suara Kiko)."
        )
        return mp3_path

    ogg_path = out_dir / f"{line.resource_stem}.ogg"
    cmd = [
        ffmpeg,
        "-y",
        "-i",
        str(mp3_path),
        *LOUDNORM_ARGS,
        "-c:a",
        "libopus",
        str(ogg_path),
    ]
    try:
        subprocess.run(
            cmd,
            check=True,
            capture_output=True,
            timeout=60,
        )
        # Drop intermediate mp3 when ogg succeeded (keeps res/raw clean).
        try:
            mp3_path.unlink()
        except OSError:
            pass
        return ogg_path
    except (subprocess.CalledProcessError, subprocess.TimeoutExpired, OSError) as exc:
        print(
            f"  [catatan] konversi ffmpeg gagal ({exc}); mempertahankan {mp3_path.name}"
        )
        return mp3_path


# ---------------------------------------------------------------------------
# CLI
# ---------------------------------------------------------------------------


def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(
        description="Generate pre-recorded Kiko voice clips (manual, developer-only).",
    )
    p.add_argument(
        "--dry-run",
        action="store_true",
        default=True,
        help="Cetak rencana saja, TANPA jaringan (default).",
    )
    p.add_argument(
        "--execute",
        action="store_true",
        help="Benar-benar memanggil layanan TTS (akan dikenakan biaya).",
    )
    p.add_argument(
        "--service",
        choices=("elevenlabs", "google"),
        default=None,
        help="Layanan TTS (wajib saat --execute bila belum bisa ditebak dari env).",
    )
    p.add_argument("--csv", type=Path, default=DEFAULT_CSV, help="Path ke kiko_lines.csv")
    p.add_argument(
        "--out-dir",
        type=Path,
        default=DEFAULT_OUT_DIR,
        help="Folder res/raw tujuan",
    )
    p.add_argument(
        "--voice-id",
        dest="voice_id",
        default=None,
        help="ElevenLabs voice id (override ELEVENLABS_VOICE_ID).",
    )
    p.add_argument(
        "--google-voice",
        default=os.environ.get("GOOGLE_TTS_VOICE", GOOGLE_VOICE_NAME),
        help=f"Nama suara Google (default {GOOGLE_VOICE_NAME}).",
    )
    p.add_argument(
        "--env-file",
        type=Path,
        default=REPO_ROOT / ".env",
        help="File .env (tidak di-commit) untuk memuat API key.",
    )
    p.add_argument(
        "--limit",
        type=int,
        default=0,
        help="Batasi jumlah baris (0 = semua) — berguna untuk uji coba kecil.",
    )
    return p


def print_plan(lines: List[Line], service: str, out_dir: Path) -> None:
    total_chars = sum(ln.chars for ln in lines)
    print("=== Rencana generate suara Kiko (DRY-RUN — tidak ada jaringan) ===")
    print(f"CSV baris     : {len(lines)}")
    print(f"Total karakter: {total_chars}")
    print(f"Layanan       : {service}")
    print(f"Folder output : {out_dir}")
    print(f"ffmpeg        : {'YA' if ffmpeg_available() else 'TIDAK (MP3 tetap disimpan)'}")
    print(f"Klip maks     : {MAX_CLIP_SECONDS} dtk, loudnorm -16 LUFS (bila ffmpeg)")
    print("-" * 60)
    for ln in lines:
        dest = out_dir / f"{ln.resource_stem}.ogg"
        print(f"  {ln.id_event:16s} v{ln.variasi}  {ln.chars:3d} chr  -> {dest.name}")
    print("-" * 60)
    print("Estimasi biaya: hitung karakter di atas × harga per karakter layanan terpilih.")
    print("Cek harga resmi saat ini:")
    print(f"  - ElevenLabs : {ELEVENLABS_TERMS_URL}")
    print(f"  - Google TTS : {GOOGLE_TTS_PRICING_URL}")
    print(f"  - Google ToS : {GOOGLE_TTS_TERMS_URL}")
    print("Setelah yakin, jalankan ulang dengan --execute untuk generate sungguhan.")


def resolve_service(explicit: Optional[str]) -> str:
    if explicit:
        return explicit
    if os.environ.get("ELEVENLABS_API_KEY"):
        return "elevenlabs"
    if os.environ.get("GOOGLE_TTS_API_KEY") or os.environ.get("GOOGLE_APPLICATION_CREDENTIALS"):
        return "google"
    return "elevenlabs"


def run_execute(lines: List[Line], service: str, args: argparse.Namespace) -> int:
    if service == "elevenlabs":
        api_key = os.environ.get("ELEVENLABS_API_KEY", "").strip()
        if not api_key:
            print(
                "ERROR: ELEVENLABS_API_KEY belum di-set. "
                "Isi lewat environment variable atau file .env (jangan commit).",
                file=sys.stderr,
            )
            return 2
        voice_id = (args.voice_id or os.environ.get("ELEVENLABS_VOICE_ID") or "").strip()
        if not voice_id:
            print(
                "ERROR: ELEVENLABS_VOICE_ID / --voice-id belum diisi. "
                "Pilih satu voice (bawaan/voice design) untuk SEMUA klip.",
                file=sys.stderr,
            )
            return 2
        print(f"ElevenLabs voice_id={voice_id} (key tersembunyi, tidak dicetak)")
    else:  # google
        has_lib_creds = bool(os.environ.get("GOOGLE_APPLICATION_CREDENTIALS"))
        has_key = bool(os.environ.get("GOOGLE_TTS_API_KEY"))
        if not has_lib_creds and not has_key:
            print(
                "ERROR: Set GOOGLE_APPLICATION_CREDENTIALS (service account JSON) "
                "atau GOOGLE_TTS_API_KEY.",
                file=sys.stderr,
            )
            return 2

    failures = 0
    for i, ln in enumerate(lines, start=1):
        print(f"[{i}/{len(lines)}] {ln.resource_stem}: {ln.teks[:48]}…")
        try:
            if service == "elevenlabs":
                raw = synthesize_elevenlabs(
                    ln.teks,
                    api_key=os.environ["ELEVENLABS_API_KEY"].strip(),
                    voice_id=(args.voice_id or os.environ["ELEVENLABS_VOICE_ID"]).strip(),
                )
                path = write_audio(
                    ln, raw, args.out_dir, source_ext="mp3", prefer_ogg=True
                )
            else:
                key = os.environ.get("GOOGLE_TTS_API_KEY", "").strip()
                if key:
                    raw = synthesize_google_rest_with_voice(
                        ln.teks, key, args.google_voice
                    )
                    path = write_audio(
                        ln, raw, args.out_dir, source_ext="ogg", prefer_ogg=True
                    )
                else:
                    raw = synthesize_google_library(ln.teks, args.google_voice)
                    if raw is None:
                        print(
                            "  ERROR: google.cloud.texttospeech tidak terpasang "
                            "dan GOOGLE_TTS_API_KEY kosong. "
                            "pip install google-cloud-texttospeech atau set API key.",
                            file=sys.stderr,
                        )
                        failures += 1
                        continue
                    path = write_audio(
                        ln, raw, args.out_dir, source_ext="ogg", prefer_ogg=True
                    )
            print(f"  OK -> {path.name} ({path.stat().st_size} bytes)")
        except (urllib.error.URLError, urllib.error.HTTPError, RuntimeError, OSError) as exc:
            # Never log request headers / keys.
            print(f"  GAGAL: {exc}", file=sys.stderr)
            failures += 1

    if failures:
        print(f"Selesai dengan {failures} kegagalan dari {len(lines)} klip.", file=sys.stderr)
        return 1
    print(f"Selesai. Semua {len(lines)} klip tertulis di {args.out_dir}")
    return 0


def main(argv: Optional[List[str]] = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)

    load_dotenv(args.env_file)
    lines = load_lines(args.csv)
    if args.limit and args.limit > 0:
        lines = lines[: args.limit]

    service = resolve_service(args.service)
    execute = bool(args.execute)

    if not execute:
        print_plan(lines, service, args.out_dir)
        return 0

    return run_execute(lines, service, args)


if __name__ == "__main__":
    sys.exit(main())
