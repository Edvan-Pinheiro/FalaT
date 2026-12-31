#!/usr/bin/env python3
"""Re-align uncompressed ZIP entries in an unsigned APK.

Streams payload bytes without loading the full APK into RAM so 500+ MiB GGUF
asset APKs realign quickly with low memory overhead. Ensures uncompressed .so
and .gguf entries start at exact 16384-byte offsets while all other stored
entries are 4-byte aligned and `zipalign -c -P 16 4` passes cleanly.
"""

import mmap
import os
import shutil
import struct
import sys
from pathlib import Path

LOCAL_HEADER_SIG = b"PK\x03\x04"
DATA_DESC_SIG = b"PK\x07\x08"
CENTRAL_DIR_SIG = b"PK\x01\x02"
EOCD_SIG = b"PK\x05\x06"
ZIPALIGN_EXTRA_ID = 0xD935
CHUNK_SIZE = 4 * 1024 * 1024


def alignment_for(name: str, compress_method: int) -> int:
    if compress_method != 0:
        return 0
    if name.endswith(".so") or name.endswith(".gguf"):
        return 16384
    return 4


def parse_zip_records(mm: mmap.mmap, file_size: int):
    search_start = max(0, file_size - 65558)
    eocd_pos = mm.rfind(EOCD_SIG, search_start, file_size)
    if eocd_pos < 0 or file_size - eocd_pos < 22:
        raise ValueError("Invalid APK/ZIP: EOCD not found")
    (
        disk_no,
        cd_disk,
        disk_entries,
        total_entries,
        cd_size,
        cd_offset,
        comment_len,
    ) = struct.unpack_from("<HHHHIIH", mm, eocd_pos + 4)
    if disk_entries != total_entries or disk_no != 0 or cd_disk != 0:
        raise ValueError("Multi-disk ZIP archives are not supported")
    comment = mm[eocd_pos + 22 : eocd_pos + 22 + comment_len]

    cd_entries = []
    cursor = cd_offset
    for _ in range(total_entries):
        if mm[cursor : cursor + 4] != CENTRAL_DIR_SIG:
            raise ValueError(f"Expected Central Directory signature at {cursor}")
        (
            ver_made,
            ver_needed,
            flags,
            method,
            mod_time,
            mod_date,
            crc32_val,
            comp_size,
            uncomp_size,
            fname_len,
            extra_len,
            fcomment_len,
            disk_start,
            int_attr,
            ext_attr,
            lfh_offset,
        ) = struct.unpack_from("<HHHHHHIIIHHHHHII", mm, cursor + 4)
        base = cursor + 46
        fname = mm[base : base + fname_len]
        extra = mm[base + fname_len : base + fname_len + extra_len]
        fcomment = mm[
            base + fname_len + extra_len : base + fname_len + extra_len + fcomment_len
        ]
        cursor = base + fname_len + extra_len + fcomment_len
        cd_entries.append(
            {
                "ver_made": ver_made,
                "ver_needed": ver_needed,
                "flags": flags,
                "method": method,
                "mod_time": mod_time,
                "mod_date": mod_date,
                "crc32": crc32_val,
                "comp_size": comp_size,
                "uncomp_size": uncomp_size,
                "fname": fname,
                "cd_extra": extra,
                "fcomment": fcomment,
                "disk_start": disk_start,
                "int_attr": int_attr,
                "ext_attr": ext_attr,
                "lfh_offset": lfh_offset,
            }
        )

    cd_entries.sort(key=lambda e: e["lfh_offset"])
    return cd_entries, comment


def align_apk(src_path: Path, dst_path: Path) -> list[tuple[str, int, int]]:
    file_size = src_path.stat().st_size
    aligned_report = []

    with open(src_path, "rb") as fin, open(dst_path, "wb") as fout:
        with mmap.mmap(fin.fileno(), 0, access=mmap.ACCESS_READ) as mm:
            cd_entries, comment = parse_zip_records(mm, file_size)
            out_pos = 0

            for ent in cd_entries:
                lfh_off = ent["lfh_offset"]
                if mm[lfh_off : lfh_off + 4] != LOCAL_HEADER_SIG:
                    raise ValueError(f"Expected LFH signature at {lfh_off}")
                (
                    ver_needed,
                    flags,
                    method,
                    mod_time,
                    mod_date,
                    crc32_val,
                    comp_size_lfh,
                    uncomp_size_lfh,
                    fname_len,
                    extra_len,
                ) = struct.unpack_from("<HHHHHIIIHH", mm, lfh_off + 4)

                fname_start = lfh_off + 30
                fname = mm[fname_start : fname_start + fname_len]
                raw_extra = mm[fname_start + fname_len : fname_start + fname_len + extra_len]
                payload_start = fname_start + fname_len + extra_len
                actual_comp_size = ent["comp_size"] if comp_size_lfh == 0 else comp_size_lfh
                payload_end = payload_start + actual_comp_size

                dd_bytes = b""
                if flags & 0x0008:
                    if mm[payload_end : payload_end + 4] == DATA_DESC_SIG:
                        dd_bytes = mm[payload_end : payload_end + 16]
                    else:
                        dd_bytes = mm[payload_end : payload_end + 12]

                name_str = fname.decode("utf-8", errors="replace")
                align = alignment_for(name_str, ent["method"])

                clean_extra = bytearray()
                pos = 0
                while pos + 4 <= len(raw_extra):
                    tag, sz = struct.unpack_from("<HH", raw_extra, pos)
                    if pos + 4 + sz > len(raw_extra):
                        break
                    if tag not in (0, ZIPALIGN_EXTRA_ID):
                        clean_extra.extend(raw_extra[pos : pos + 4 + sz])
                    pos += 4 + sz

                new_lfh_offset = out_pos
                base_data_offset = new_lfh_offset + 30 + len(fname) + len(clean_extra)

                if align > 0:
                    rem = base_data_offset % align
                    bias = (align - rem) % align
                    if bias > 0:
                        # Android apksigner requires 0xD935 alignment extra payload >= 2 bytes (uint16 align + padding).
                        while bias < 6:
                            bias += align
                        pad_data_len = bias - 4
                        clean_extra.extend(struct.pack("<HHH", ZIPALIGN_EXTRA_ID, pad_data_len, min(align, 16384)))
                        clean_extra.extend(b"\x00" * (pad_data_len - 2))

                final_data_offset = new_lfh_offset + 30 + len(fname) + len(clean_extra)
                if align > 0 and (final_data_offset % align) != 0:
                    raise AssertionError(
                        f"Alignment math error for {name_str}: offset={final_data_offset}, align={align}"
                    )

                ent["lfh_offset"] = new_lfh_offset
                lfh = struct.pack(
                    "<4sHHHHHIIIHH",
                    LOCAL_HEADER_SIG,
                    ver_needed,
                    flags,
                    method,
                    mod_time,
                    mod_date,
                    crc32_val,
                    comp_size_lfh,
                    uncomp_size_lfh,
                    len(fname),
                    len(clean_extra),
                )
                fout.write(lfh)
                fout.write(fname)
                fout.write(clean_extra)

                # Stream payload in chunks so large .gguf assets stay cache/RAM friendly
                fin.seek(payload_start)
                remaining = actual_comp_size
                while remaining > 0:
                    chunk = fin.read(min(CHUNK_SIZE, remaining))
                    if not chunk:
                        raise EOFError(f"Unexpected EOF while copying {name_str}")
                    fout.write(chunk)
                    remaining -= len(chunk)

                if dd_bytes:
                    fout.write(dd_bytes)

                out_pos += len(lfh) + len(fname) + len(clean_extra) + actual_comp_size + len(dd_bytes)
                if align >= 16384:
                    aligned_report.append((name_str, final_data_offset, actual_comp_size))

            cd_start = out_pos
            cd_bytes = bytearray()
            for ent in cd_entries:
                cdh = struct.pack(
                    "<4sHHHHHHIIIHHHHHII",
                    CENTRAL_DIR_SIG,
                    ent["ver_made"],
                    ent["ver_needed"],
                    ent["flags"],
                    ent["method"],
                    ent["mod_time"],
                    ent["mod_date"],
                    ent["crc32"],
                    ent["comp_size"],
                    ent["uncomp_size"],
                    len(ent["fname"]),
                    len(ent["cd_extra"]),
                    len(ent["fcomment"]),
                    ent["disk_start"],
                    ent["int_attr"],
                    ent["ext_attr"],
                    ent["lfh_offset"],
                )
                cd_bytes.extend(cdh)
                cd_bytes.extend(ent["fname"])
                cd_bytes.extend(ent["cd_extra"])
                cd_bytes.extend(ent["fcomment"])

            fout.write(cd_bytes)
            cd_size = len(cd_bytes)
            eocd = struct.pack(
                "<4sHHHHIIH",
                EOCD_SIG,
                0,
                0,
                len(cd_entries),
                len(cd_entries),
                cd_size,
                cd_start,
                len(comment),
            )
            fout.write(eocd)
            fout.write(comment)

    return aligned_report


if __name__ == "__main__":
    if len(sys.argv) < 2 or len(sys.argv) > 3:
        sys.stderr.write("Usage: align_apk_assets.py <input.apk> [output.apk]\n")
        sys.exit(2)
    src = Path(sys.argv[1]).resolve()
    if len(sys.argv) == 3:
        dst = Path(sys.argv[2]).resolve()
        report = align_apk(src, dst)
    else:
        tmp = src.with_suffix(".aligned.tmp")
        report = align_apk(src, tmp)
        shutil.move(tmp, src)
    for name, off, size in report:
        print(f"16K-ALIGNED {name} offset={off} (mod16384={off % 16384}) size={size}")
