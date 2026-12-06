"""Render the Markdown report with ReportLab (requires reportlab)."""
from pathlib import Path
import re
from xml.sax.saxutils import escape
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.pagesizes import A4
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Preformatted, KeepTogether, PageBreak
import os

ROOT = Path(__file__).resolve().parents[1]
source = ROOT / "docs/REPORT.md"
target = ROOT / "output/pdf/individual-report.pdf"
target.parent.mkdir(parents=True, exist_ok=True)
font = os.environ.get("REPORT_FONT", "C:/Windows/Fonts/arial.ttf")
pdfmetrics.registerFont(TTFont("Report", font))
pdfmetrics.registerFont(TTFont("ReportBold", "C:/Windows/Fonts/arialbd.ttf"))
pdfmetrics.registerFont(TTFont("ReportCJK", "C:/Windows/Fonts/simhei.ttf"))
body = ParagraphStyle("body", fontName="Report", fontSize=10, leading=14.5, spaceAfter=8, textColor=colors.HexColor("#263238"))
styles = {
    1: ParagraphStyle("title", parent=body, fontName="ReportBold", fontSize=22, leading=31, spaceAfter=16, textColor=colors.HexColor("#153448")),
    2: ParagraphStyle("section", parent=body, fontName="ReportBold", fontSize=14, leading=22, spaceBefore=14, spaceAfter=8, keepWithNext=True, textColor=colors.HexColor("#153448")),
    3: ParagraphStyle("subsection", parent=body, fontSize=11, leading=18, spaceBefore=9, keepWithNext=True),
}
code_style = ParagraphStyle("code", parent=body, fontSize=8, leading=12, backColor=colors.HexColor("#F1F5F7"), borderPadding=7)
source_text = source.read_text(encoding="utf-8")
report_date = re.search(r"^Report date: (.*?) \|", source_text, re.MULTILINE).group(1)
story = []
paragraph = []
def formatted(text):
    text = escape(text)
    text = re.sub(r"[\u3400-\u9fff]+", lambda match: '<font name="ReportCJK">' + match.group(0) + "</font>", text)
    return re.sub(r"https://[^\s]+", lambda match: '<link href="' + match.group(0) + '" color="#174C6B">' + match.group(0) + '</link>', text)

def flush():
    if paragraph:
        text = formatted(" ".join(paragraph))
        text = re.sub(r"`([^`]+)`", r"<font color='#174C6B'>\1</font>", text)
        story.append(Paragraph(text, body))
        paragraph.clear()
code = None
for line in source_text.splitlines():
    if line.startswith("```"):
        flush()
        if code is None:
            code = []
        else:
            for item in code:
                story.append(Paragraph(escape(item) or " ", code_style))
            story.append(Spacer(1, 8))
            code = None
        continue
    if code is not None:
        code.append(line)
        continue
    heading = re.match(r"^(#{1,3}) (.*)$", line)
    if heading:
        flush()
        if heading.group(2).split(" ", 1)[0] in {"3", "5", "7", "9"}:
            story.append(PageBreak())
        story.append(Paragraph(escape(heading.group(2)), styles[len(heading.group(1))]))
    elif not line.strip():
        flush()
    elif line.startswith("- "):
        flush()
        story.append(Paragraph("- " + formatted(line[2:]), body))
    else:
        paragraph.append(line)
flush()
def footer(canvas, doc):
    canvas.saveState()
    canvas.setFont("Report", 8)
    canvas.setFillColor(colors.HexColor("#607D8B"))
    canvas.drawString(46, 28, f"Software Development Tools | Individual Assignment | {report_date}")
    canvas.drawRightString(A4[0]-46, 28, str(doc.page))
    canvas.restoreState()
doc = SimpleDocTemplate(str(target), pagesize=A4, rightMargin=46, leftMargin=46, topMargin=44, bottomMargin=48,
                        title="Spring Expense Tracker Individual Assignment Report", author="开俊涵 202583930010 软件工程01班")
doc.build(story, onFirstPage=footer, onLaterPages=footer)
print(target)
