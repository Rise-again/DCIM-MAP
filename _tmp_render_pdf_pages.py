# -*- coding: utf-8 -*-
from __future__ import annotations

import argparse
import os
import sys


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--pdf", required=True)
    parser.add_argument("--output-dir", required=True)
    parser.add_argument("--package-dir", required=True)
    parser.add_argument("--dpi", type=int, default=180)
    args = parser.parse_args()

    sys.path.insert(0, args.package_dir)
    import fitz  # type: ignore

    os.makedirs(args.output_dir, exist_ok=True)
    document = fitz.open(args.pdf)
    for index, page in enumerate(document, start=1):
        pix = page.get_pixmap(dpi=args.dpi, alpha=False)
        out = os.path.join(args.output_dir, f"preview-page-{index:02d}.png")
        pix.save(out)
        print(out)
    print(f"PAGES={document.page_count}")
    document.close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
