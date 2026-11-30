# -*- coding: utf-8 -*-
from __future__ import annotations

import argparse
import os
import sys


def load_docx(package_dir: str | None) -> None:
    if package_dir:
        sys.path.insert(0, package_dir)


def set_cell_margins(cell, top=90, start=110, bottom=90, end=110) -> None:
    from docx.oxml import OxmlElement
    from docx.oxml.ns import qn

    tc = cell._tc
    tc_pr = tc.get_or_add_tcPr()
    tc_mar = tc_pr.first_child_found_in("w:tcMar")
    if tc_mar is None:
        tc_mar = OxmlElement("w:tcMar")
        tc_pr.append(tc_mar)
    for margin_name, value in {
        "top": top,
        "start": start,
        "bottom": bottom,
        "end": end,
    }.items():
        node = tc_mar.find(qn(f"w:{margin_name}"))
        if node is None:
            node = OxmlElement(f"w:{margin_name}")
            tc_mar.append(node)
        node.set(qn("w:w"), str(value))
        node.set(qn("w:type"), "dxa")


def shade_cell(cell, fill: str) -> None:
    from docx.oxml import OxmlElement
    from docx.oxml.ns import qn

    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_text(cell, text: str, *, bold=False, fill: str | None = None) -> None:
    from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT
    from docx.oxml.ns import qn
    from docx.shared import Pt, RGBColor

    cell.text = ""
    paragraph = cell.paragraphs[0]
    paragraph.paragraph_format.space_before = Pt(0)
    paragraph.paragraph_format.space_after = Pt(0)
    paragraph.paragraph_format.line_spacing = 1.12
    run = paragraph.add_run(text)
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(9)
    run.font.bold = bold
    run.font.color.rgb = RGBColor(20, 28, 38)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
    set_cell_margins(cell)
    if fill:
        shade_cell(cell, fill)


def set_table_borders(table) -> None:
    from docx.oxml import OxmlElement
    from docx.oxml.ns import qn

    tbl = table._tbl
    tbl_pr = tbl.tblPr
    borders = tbl_pr.first_child_found_in("w:tblBorders")
    if borders is None:
        borders = OxmlElement("w:tblBorders")
        tbl_pr.append(borders)
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        tag = f"w:{edge}"
        element = borders.find(qn(tag))
        if element is None:
            element = OxmlElement(tag)
            borders.append(element)
        element.set(qn("w:val"), "single")
        element.set(qn("w:sz"), "4")
        element.set(qn("w:space"), "0")
        element.set(qn("w:color"), "D7DEE8")


def set_table_width(table, widths) -> None:
    from docx.oxml.ns import qn
    from docx.shared import Inches

    table.autofit = False
    for row in table.rows:
        for index, width in enumerate(widths):
            cell = row.cells[index]
            cell.width = Inches(width)
            tc_w = cell._tc.get_or_add_tcPr().tcW
            tc_w.set(qn("w:w"), str(int(width * 1440)))
            tc_w.set(qn("w:type"), "dxa")


def add_paragraph(doc, text: str, *, size=10.5, bold=False, color="111827", before=0, after=6, align=None):
    from docx.enum.text import WD_ALIGN_PARAGRAPH
    from docx.oxml.ns import qn
    from docx.shared import Pt, RGBColor

    paragraph = doc.add_paragraph()
    paragraph.paragraph_format.space_before = Pt(before)
    paragraph.paragraph_format.space_after = Pt(after)
    paragraph.paragraph_format.line_spacing = 1.18
    if align == "center":
        paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    elif align == "right":
        paragraph.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    run = paragraph.add_run(text)
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.color.rgb = RGBColor.from_string(color)
    return paragraph


def add_section_title(doc, text: str) -> None:
    add_paragraph(doc, text, size=13, bold=True, color="1F4D78", before=10, after=5)


def add_info_table(doc, rows) -> None:
    from docx.enum.table import WD_TABLE_ALIGNMENT
    from docx.shared import Pt

    table = doc.add_table(rows=len(rows), cols=4)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_table_borders(table)
    set_table_width(table, [1.15, 2.2, 1.15, 2.2])
    for index, row in enumerate(rows):
        cells = table.rows[index].cells
        set_cell_text(cells[0], row[0], bold=True, fill="F2F5F9")
        set_cell_text(cells[1], row[1])
        set_cell_text(cells[2], row[2], bold=True, fill="F2F5F9")
        set_cell_text(cells[3], row[3])
        table.rows[index].height = Pt(26)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def add_matrix_table(doc, headers, rows, widths) -> None:
    from docx.enum.table import WD_TABLE_ALIGNMENT
    from docx.shared import Pt

    table = doc.add_table(rows=len(rows) + 1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_table_borders(table)
    set_table_width(table, widths)
    for index, header in enumerate(headers):
        set_cell_text(table.rows[0].cells[index], header, bold=True, fill="E8EEF5")
    table.rows[0].height = Pt(24)
    for r_index, row in enumerate(rows, start=1):
        for c_index, value in enumerate(row):
            set_cell_text(table.rows[r_index].cells[c_index], value)
        table.rows[r_index].height = Pt(30)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def add_footer(doc) -> None:
    from docx.enum.text import WD_ALIGN_PARAGRAPH
    from docx.oxml import OxmlElement
    from docx.oxml.ns import qn
    from docx.shared import Pt, RGBColor

    footer = doc.sections[0].footer
    paragraph = footer.paragraphs[0]
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = paragraph.add_run("入职信息填写模板 | 第 ")
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(8)
    run.font.color.rgb = RGBColor(107, 114, 128)
    fld_begin = OxmlElement("w:fldChar")
    fld_begin.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = "PAGE"
    fld_end = OxmlElement("w:fldChar")
    fld_end.set(qn("w:fldCharType"), "end")
    run._r.append(fld_begin)
    run._r.append(instr)
    run._r.append(fld_end)
    tail = paragraph.add_run(" 页")
    tail.font.name = "Microsoft YaHei"
    tail._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    tail.font.size = Pt(8)
    tail.font.color.rgb = RGBColor(107, 114, 128)


def build(output_path: str) -> None:
    from docx import Document
    from docx.enum.section import WD_SECTION
    from docx.enum.text import WD_ALIGN_PARAGRAPH
    from docx.oxml.ns import qn
    from docx.shared import Cm, Pt, RGBColor

    doc = Document()
    section = doc.sections[0]
    section.page_height = Cm(29.7)
    section.page_width = Cm(21)
    section.top_margin = Cm(1.55)
    section.bottom_margin = Cm(1.55)
    section.left_margin = Cm(1.55)
    section.right_margin = Cm(1.55)
    section.header_distance = Cm(0.8)
    section.footer_distance = Cm(0.8)

    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Microsoft YaHei"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    normal.font.size = Pt(10.5)
    normal.paragraph_format.space_after = Pt(6)
    normal.paragraph_format.line_spacing = 1.18

    title = add_paragraph(doc, "入职信息填写模板", size=22, bold=True, color="0B2545", before=0, after=2, align="center")
    subtitle = add_paragraph(
        doc,
        "适用于新员工/实习生入职登记，可直接在空白处填写或打印后手写",
        size=9,
        color="6B7280",
        before=0,
        after=8,
        align="center",
    )

    add_section_title(doc, "一、基本信息")
    add_info_table(
        doc,
        [
            ("姓名", "________________", "性别", "□ 男  □ 女"),
            ("出生日期", "____ 年 ____ 月 ____ 日", "民族", "________________"),
            ("身份证号", "________________________________", "政治面貌", "________________"),
            ("手机号码", "________________", "常用邮箱", "____________________________"),
            ("微信号", "________________", "现居住地址", "________________________________"),
            ("户籍地址", "________________________________", "婚育情况", "□ 未婚  □ 已婚  □ 其他"),
        ],
    )

    add_section_title(doc, "二、岗位与入职信息")
    add_info_table(
        doc,
        [
            ("应聘/入职岗位", "________________", "部门", "________________"),
            ("入职日期", "____ 年 ____ 月 ____ 日", "试用期", "□ 无  □ 1个月  □ 3个月  □ 6个月"),
            ("工作地点", "________________", "直属上级", "________________"),
            ("用工类型", "□ 实习  □ 正式  □ 兼职  □ 外包", "约定薪资", "________________"),
        ],
    )

    add_section_title(doc, "三、教育经历")
    add_matrix_table(
        doc,
        ["起止时间", "学校/机构", "专业", "学历/学位", "是否毕业"],
        [
            ["____/____ - ____/____", "________________", "________________", "____________", "□ 是  □ 否"],
            ["____/____ - ____/____", "________________", "________________", "____________", "□ 是  □ 否"],
        ],
        [1.28, 1.9, 1.55, 1.25, 0.95],
    )

    add_section_title(doc, "四、工作/实习经历")
    add_matrix_table(
        doc,
        ["起止时间", "公司/组织", "岗位", "主要职责", "离职原因"],
        [
            ["____/____ - ____/____", "________________", "____________", "____________________________", "____________"],
            ["____/____ - ____/____", "________________", "____________", "____________________________", "____________"],
        ],
        [1.15, 1.55, 1.1, 2.3, 0.85],
    )

    add_section_title(doc, "五、紧急联系人")
    add_matrix_table(
        doc,
        ["姓名", "关系", "联系电话", "联系地址/备注"],
        [
            ["________________", "________", "________________", "________________________________"],
            ["________________", "________", "________________", "________________________________"],
        ],
        [1.35, 0.9, 1.55, 3.1],
    )

    doc.add_section(WD_SECTION.NEW_PAGE)

    add_section_title(doc, "六、工资卡与个税信息")
    add_info_table(
        doc,
        [
            ("开户姓名", "________________", "开户银行", "____________________________"),
            ("银行卡号", "________________________________", "开户支行", "____________________________"),
            ("纳税人识别号", "同身份证号 / __________________", "是否首次就业", "□ 是  □ 否"),
            ("个税专项附加扣除", "□ 无  □ 子女教育  □ 继续教育  □ 房贷/房租  □ 赡养老人", "备注", "________________"),
        ],
    )

    add_section_title(doc, "七、社保与公积金信息")
    add_info_table(
        doc,
        [
            ("社保缴纳城市", "________________", "公积金缴纳城市", "________________"),
            ("是否已有社保账户", "□ 是  □ 否  □ 不确定", "是否已有公积金账户", "□ 是  □ 否  □ 不确定"),
            ("上家公司停缴日期", "____ 年 ____ 月", "是否需要转移", "□ 是  □ 否  □ 待确认"),
            ("参保备注", "________________________________", "公积金备注", "________________________________"),
        ],
    )

    add_section_title(doc, "八、入职材料清单")
    add_matrix_table(
        doc,
        ["材料", "提交状态", "备注"],
        [
            ["身份证正反面复印件/照片", "□ 已提交  □ 待提交  □ 不适用", "____________________________"],
            ["银行卡照片/复印件", "□ 已提交  □ 待提交  □ 不适用", "____________________________"],
            ["学历/学位证明", "□ 已提交  □ 待提交  □ 不适用", "____________________________"],
            ["离职证明/实习证明", "□ 已提交  □ 待提交  □ 不适用", "____________________________"],
            ["一寸/二寸证件照", "□ 已提交  □ 待提交  □ 不适用", "____________________________"],
            ["体检报告", "□ 已提交  □ 待提交  □ 不适用", "____________________________"],
            ["其他材料", "□ 已提交  □ 待提交  □ 不适用", "____________________________"],
        ],
        [2.45, 2.25, 2.25],
    )

    add_section_title(doc, "九、个人声明与签字")
    add_paragraph(
        doc,
        "本人确认以上信息真实、准确、完整。如信息发生变化，将及时通知公司人事/行政人员更新。",
        size=10,
        color="111827",
        before=0,
        after=6,
    )
    add_info_table(
        doc,
        [
            ("员工签字", "________________", "填写日期", "____ 年 ____ 月 ____ 日"),
            ("HR/经办人", "________________", "审核日期", "____ 年 ____ 月 ____ 日"),
        ],
    )

    add_footer(doc)
    os.makedirs(os.path.dirname(output_path), exist_ok=True)
    doc.save(output_path)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", required=True)
    parser.add_argument("--package-dir")
    args = parser.parse_args()
    load_docx(args.package_dir)
    from docx.oxml.ns import qn  # noqa: F401

    build(args.output)
    print(args.output)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
