"""Builds the four Vidhilok documents as PDFs, next to their Markdown files.

Run from anywhere:  python D:\\vidhilok\\docs\\build_pdfs.py
Needs: Python package `markdown`, and Google Chrome or Microsoft Edge (used to print the PDF).
"""
import re
import subprocess
import sys
import tempfile
from pathlib import Path

import markdown

DOCS = Path(__file__).resolve().parent
FILES = [
    ("PRD.md", "Vidhilok_1_Product_Requirements.pdf", "Product Requirements Document"),
    ("ENGINEERING.md", "Vidhilok_2_Engineering_Requirements.pdf", "Engineering Requirements Document"),
    ("DATABASE.md", "Vidhilok_3_Database_Design.pdf", "Database Design"),
    ("API.md", "Vidhilok_4_API_Design.pdf", "API Design"),
    ("DESIGN.md", "Vidhilok_5_Design_System.pdf", "Design System"),
    ("LIBRARY_DESIGN.md", "Vidhilok_6_Library_Design_Concepts.pdf", "Granth Sangrah (Scriptures) Design Concepts"),
]
PDF_NAME = {md: pdf for md, pdf, _ in FILES}
BROWSERS = [
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
]

CSS = """
@page { size: A4; margin: 18mm 16mm 20mm 16mm;
  @bottom-left { content: "Vidhilok (विधिलोक) · %(title)s"; font: 8pt 'Segoe UI', 'Nirmala UI', sans-serif; color: #7a6a5c; }
  @bottom-right { content: "Page " counter(page) " of " counter(pages); font: 8pt 'Segoe UI', sans-serif; color: #7a6a5c; }
}
html { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
body { font-family: 'Segoe UI', 'Nirmala UI', 'Mangal', sans-serif; font-size: 10pt; line-height: 1.5; color: #2b1b12; }
.band { height: 6px; background: linear-gradient(90deg, #b3201f 0 70%%, #f2b10a 70%% 100%%); margin-bottom: 14px; }
h1 { font-size: 21pt; color: #7a1414; margin: 0 0 10px; line-height: 1.25; }
h2 { font-size: 14pt; color: #b3201f; border-bottom: 1.5px solid #f2b10a; padding-bottom: 3px; margin: 22px 0 8px; break-after: avoid; }
h3 { font-size: 11.5pt; color: #7a1414; margin: 16px 0 6px; break-after: avoid; }
p, li { margin: 4px 0; }
ul, ol { padding-left: 20px; }
table { border-collapse: collapse; width: 100%%; margin: 8px 0 12px; font-size: 8.8pt; }
th { background: #fbeed6; color: #2b1b12; text-align: left; font-weight: 600; }
th, td { border: 1px solid #e3cfae; padding: 4px 6px; vertical-align: top; }
tr { break-inside: avoid; }
thead:has(th:empty + th:empty) { display: none; }
tbody tr:nth-child(even) td { background: #fffaf1; }
code { font-family: Consolas, 'Cascadia Mono', monospace; font-size: 8.6pt; background: #f6efe3; padding: 0 3px; border-radius: 3px; }
pre { background: #fbf6ee; border: 1px solid #e3cfae; border-left: 3px solid #b3201f; padding: 8px 10px; border-radius: 4px;
      font-size: 8.2pt; line-height: 1.35; white-space: pre-wrap; break-inside: avoid; }
pre code { background: none; padding: 0; font-size: inherit; }
hr { border: none; border-top: 1px solid #e3cfae; margin: 16px 0; }
a { color: #b3201f; text-decoration: none; }
strong { color: #2b1b12; }
"""


def find_browser() -> str:
    for path in BROWSERS:
        if Path(path).exists():
            return path
    sys.exit("Chrome or Edge not found.")


def to_html(md_text: str, title: str) -> str:
    body = markdown.markdown(md_text, extensions=["tables", "fenced_code", "sane_lists"])
    # Links between the documents point to the PDFs.
    body = re.sub(r'href="([A-Z_]+\.md)"', lambda m: f'href="{PDF_NAME.get(m.group(1), m.group(1))}"', body)
    # Table cells holding only an ID (E-P1, R-PAY-8, D-01, G1) stay on one line.
    body = re.sub(r"<td>([A-Z][A-Za-z]{0,6}(?:-[A-Z0-9]+)*\d*)</td>", r'<td style="white-space:nowrap">\1</td>', body)
    return (
        '<!DOCTYPE html><html lang="en"><head><meta charset="utf-8">'
        f"<title>Vidhilok · {title}</title><style>{CSS % {'title': title}}</style></head>"
        f'<body><div class="band"></div>{body}</body></html>'
    )


def main() -> None:
    browser = find_browser()
    with tempfile.TemporaryDirectory() as tmp:
        for md_name, pdf_name, title in FILES:
            html_path = Path(tmp) / (Path(md_name).stem + ".html")
            html_path.write_text(to_html((DOCS / md_name).read_text(encoding="utf-8"), title), encoding="utf-8")
            pdf_path = DOCS / pdf_name
            subprocess.run(
                [browser, "--headless", "--disable-gpu", "--no-pdf-header-footer",
                 f"--user-data-dir={Path(tmp) / 'profile'}",
                 f"--print-to-pdf={pdf_path}", html_path.as_uri()],
                check=True, capture_output=True, timeout=120,
            )
            print(f"{pdf_name}: {pdf_path.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
