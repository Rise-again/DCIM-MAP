from __future__ import annotations

from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs" / "留迹_账号系统与社群功能开发计划_最终版.docx"


COLORS = {
    "primary": "1D4ED8",
    "primary_dark": "0F172A",
    "soft_blue": "EAF2FF",
    "soft_green": "EAF7EF",
    "soft_orange": "FFF4E6",
    "soft_red": "FEECEC",
    "border": "CBD5E1",
    "header_fill": "DBEAFE",
    "text": "111827",
    "muted": "64748B",
    "white": "FFFFFF",
}


def set_cell_shading(cell, fill: str) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_borders(cell, color: str = COLORS["border"], size: str = "6") -> None:
    tc = cell._tc
    tc_pr = tc.get_or_add_tcPr()
    borders = tc_pr.first_child_found_in("w:tcBorders")
    if borders is None:
        borders = OxmlElement("w:tcBorders")
        tc_pr.append(borders)
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        tag = f"w:{edge}"
        element = borders.find(qn(tag))
        if element is None:
            element = OxmlElement(tag)
            borders.append(element)
        element.set(qn("w:val"), "single")
        element.set(qn("w:sz"), size)
        element.set(qn("w:space"), "0")
        element.set(qn("w:color"), color)


def set_cell_margins(cell, top=120, start=140, bottom=120, end=140) -> None:
    tc = cell._tc
    tc_pr = tc.get_or_add_tcPr()
    mar = tc_pr.first_child_found_in("w:tcMar")
    if mar is None:
        mar = OxmlElement("w:tcMar")
        tc_pr.append(mar)
    for m, v in {"top": top, "start": start, "bottom": bottom, "end": end}.items():
        node = mar.find(qn(f"w:{m}"))
        if node is None:
            node = OxmlElement(f"w:{m}")
            mar.append(node)
        node.set(qn("w:w"), str(v))
        node.set(qn("w:type"), "dxa")


def set_table_width(table, width_twips: int) -> None:
    tbl = table._tbl
    tbl_pr = tbl.tblPr
    tbl_w = tbl_pr.find(qn("w:tblW"))
    if tbl_w is None:
        tbl_w = OxmlElement("w:tblW")
        tbl_pr.append(tbl_w)
    tbl_w.set(qn("w:w"), str(width_twips))
    tbl_w.set(qn("w:type"), "dxa")


def set_cell_width(cell, width_twips: int) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    tc_w = tc_pr.find(qn("w:tcW"))
    if tc_w is None:
        tc_w = OxmlElement("w:tcW")
        tc_pr.append(tc_w)
    tc_w.set(qn("w:w"), str(width_twips))
    tc_w.set(qn("w:type"), "dxa")


def set_repeat_table_header(row) -> None:
    tr_pr = row._tr.get_or_add_trPr()
    tbl_header = OxmlElement("w:tblHeader")
    tbl_header.set(qn("w:val"), "true")
    tr_pr.append(tbl_header)


def set_para_font(paragraph, size=10.5, color=COLORS["text"], bold=None) -> None:
    for run in paragraph.runs:
        run.font.name = "Microsoft YaHei"
        run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        run.font.size = Pt(size)
        run.font.color.rgb = RGBColor.from_string(color)
        if bold is not None:
            run.bold = bold


def add_title(doc: Document, text: str, subtitle: str) -> None:
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(64)
    p.paragraph_format.space_after = Pt(10)
    r = p.add_run(text)
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(26)
    r.bold = True
    r.font.color.rgb = RGBColor.from_string(COLORS["primary_dark"])

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_after = Pt(24)
    r = p.add_run(subtitle)
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(13)
    r.font.color.rgb = RGBColor.from_string(COLORS["muted"])


def add_meta_table(doc: Document) -> None:
    table = doc.add_table(rows=4, cols=2)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_table_width(table, 8600)
    rows = [
        ("项目名称", "留迹 / 地图相册"),
        ("规划范围", "账号注册登录管理、社群交流功能、本地开发到云端部署路径"),
        ("技术方向", "Android Kotlin + Ktor + PostgreSQL + Flyway + Docker Compose"),
        ("文档日期", "2026年5月1日"),
    ]
    for row, (label, value) in zip(table.rows, rows):
        set_cell_width(row.cells[0], 1800)
        set_cell_width(row.cells[1], 6800)
        for cell in row.cells:
            set_cell_borders(cell)
            set_cell_margins(cell)
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
        set_cell_shading(row.cells[0], COLORS["header_fill"])
        row.cells[0].paragraphs[0].add_run(label).bold = True
        row.cells[1].paragraphs[0].add_run(value)
        set_para_font(row.cells[0].paragraphs[0], 10, COLORS["primary_dark"])
        set_para_font(row.cells[1].paragraphs[0], 10, COLORS["text"])


def add_heading(doc: Document, text: str, level: int = 1) -> None:
    p = doc.add_heading(level=level)
    p.clear()
    p.paragraph_format.keep_with_next = True
    r = p.add_run(text)
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.bold = True
    if level == 1:
        r.font.size = Pt(16)
        r.font.color.rgb = RGBColor.from_string(COLORS["primary"])
        p.paragraph_format.space_before = Pt(18)
        p.paragraph_format.space_after = Pt(8)
    elif level == 2:
        r.font.size = Pt(13)
        r.font.color.rgb = RGBColor.from_string(COLORS["primary_dark"])
        p.paragraph_format.space_before = Pt(12)
        p.paragraph_format.space_after = Pt(6)
    else:
        r.font.size = Pt(11.5)
        r.font.color.rgb = RGBColor.from_string(COLORS["primary_dark"])
        p.paragraph_format.space_before = Pt(8)
        p.paragraph_format.space_after = Pt(4)


def add_body(doc: Document, text: str, bold_prefix: str | None = None) -> None:
    p = doc.add_paragraph()
    p.paragraph_format.line_spacing = 1.18
    p.paragraph_format.space_after = Pt(5)
    if bold_prefix and text.startswith(bold_prefix):
        r = p.add_run(bold_prefix)
        r.bold = True
        r.font.name = "Microsoft YaHei"
        r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        r.font.size = Pt(10.5)
        r.font.color.rgb = RGBColor.from_string(COLORS["primary_dark"])
        rest = text[len(bold_prefix):]
        r = p.add_run(rest)
    else:
        r = p.add_run(text)
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(10.5)
    r.font.color.rgb = RGBColor.from_string(COLORS["text"])


def add_bullets(doc: Document, items: list[str]) -> None:
    for item in items:
        p = doc.add_paragraph(style="List Bullet")
        p.paragraph_format.space_after = Pt(3)
        p.paragraph_format.line_spacing = 1.12
        p.add_run(item)
        set_para_font(p, 10.2)


def add_numbered(doc: Document, items: list[str]) -> None:
    for item in items:
        p = doc.add_paragraph(style="List Number")
        p.paragraph_format.space_after = Pt(3)
        p.paragraph_format.line_spacing = 1.12
        p.add_run(item)
        set_para_font(p, 10.2)


def add_callout(doc: Document, title: str, body: str, fill: str = COLORS["soft_blue"]) -> None:
    table = doc.add_table(rows=1, cols=1)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_table_width(table, 8600)
    cell = table.cell(0, 0)
    set_cell_shading(cell, fill)
    set_cell_borders(cell, COLORS["border"])
    set_cell_margins(cell, top=180, start=220, bottom=180, end=220)
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(4)
    r = p.add_run(title)
    r.bold = True
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(11)
    r.font.color.rgb = RGBColor.from_string(COLORS["primary_dark"])
    p2 = cell.add_paragraph()
    p2.paragraph_format.line_spacing = 1.15
    p2.add_run(body)
    set_para_font(p2, 10)
    doc.add_paragraph().paragraph_format.space_after = Pt(1)


def add_table(doc: Document, headers: list[str], rows: list[list[str]], widths: list[int] | None = None) -> None:
    table = doc.add_table(rows=1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_table_width(table, 9000)
    hdr = table.rows[0]
    set_repeat_table_header(hdr)
    for i, h in enumerate(headers):
        cell = hdr.cells[i]
        set_cell_shading(cell, COLORS["header_fill"])
        set_cell_borders(cell)
        set_cell_margins(cell, top=130, start=120, bottom=130, end=120)
        cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
        cell.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
        cell.paragraphs[0].add_run(h).bold = True
        set_para_font(cell.paragraphs[0], 9.4, COLORS["primary_dark"])
        if widths:
            set_cell_width(cell, widths[i])
    for row_data in rows:
        row = table.add_row()
        for i, value in enumerate(row_data):
            cell = row.cells[i]
            set_cell_borders(cell)
            set_cell_margins(cell, top=120, start=120, bottom=120, end=120)
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            if widths:
                set_cell_width(cell, widths[i])
            p = cell.paragraphs[0]
            p.paragraph_format.line_spacing = 1.08
            if i == 0 and len(headers) <= 4:
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            else:
                p.alignment = WD_ALIGN_PARAGRAPH.LEFT
            p.add_run(value)
            set_para_font(p, 9.2)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def add_acceptance(doc: Document, items: list[str]) -> None:
    table = doc.add_table(rows=1, cols=2)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_table_width(table, 8600)
    headers = ("序号", "验收标准")
    for i, h in enumerate(headers):
        cell = table.rows[0].cells[i]
        set_cell_shading(cell, COLORS["soft_green"])
        set_cell_borders(cell)
        set_cell_margins(cell)
        cell.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
        cell.paragraphs[0].add_run(h).bold = True
        set_para_font(cell.paragraphs[0], 9.5, COLORS["primary_dark"])
        set_cell_width(cell, 900 if i == 0 else 7700)
    for idx, item in enumerate(items, 1):
        row = table.add_row()
        row.cells[0].paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
        row.cells[0].paragraphs[0].add_run(str(idx))
        row.cells[1].paragraphs[0].add_run(item)
        for i, cell in enumerate(row.cells):
            set_cell_borders(cell)
            set_cell_margins(cell)
            set_cell_width(cell, 900 if i == 0 else 7700)
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            set_para_font(cell.paragraphs[0], 9.3)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def add_stage_25_detail(doc: Document) -> None:
    add_heading(doc, "阶段 2.5 专项设计：账号数据隔离与本地照片归属", 3)
    add_body(
        doc,
        "阶段 2.5 的核心目标是把地图相册从“这台手机的一套照片数据”升级为“当前登录账号的一套照片数据”。该阶段不做云端照片上传，但必须先解决账号隔离、旧数据归属、系统相册导入授权和同步任务竞态，避免后续社群、云同步和多账号切换时发生数据串号或隐私泄露。",
    )
    add_callout(
        doc,
        "阶段边界",
        "本阶段只做本地账号隔离：Room 照片数据、系统相册同步、地图查询、拍照保存都必须绑定当前 userId。云端照片表、照片上传、多设备同步和家庭共享相册留到后续云同步阶段。",
        COLORS["soft_blue"],
    )

    add_table(
        doc,
        ["设计项", "最终规则", "原因"],
        [
            ["照片归属", "PhotoEntity 必须新增 ownerUserId；所有查询、插入、同步、拍照保存都带当前 userId", "建立账号级照片库，防止 A/B 账号互相看到照片点位"],
            ["旧数据迁移", "旧照片 ownerUserId 保持 null，不做先到先得自动归属；登录后弹窗确认是否归属当前账号", "避免家人或临时账号先登录后错误接收历史照片"],
            ["新账号导入", "新账号首次登录不得悄悄导入整机相册，必须询问是否导入本机照片", "系统相册是设备级资源，不应默认变成账号资产"],
            ["同步竞态", "同步 Job 绑定 activeUserId；退出或切换账号时取消 Job 和相册监听；每批写入前校验 userId", "防止正在同步时账号变化导致数据写入旧账号或错误账号"],
            ["UI 残影", "退出登录和切换账号时立即清空照片列表、地图点位和详情弹窗，再加载新账号数据", "避免用户短暂看到上一个账号的照片位置"],
            ["本地残留", "退出登录提供“保留本机缓存/清除当前账号本地数据”选项；删除只作用于当前 userId", "兼顾隐私保护和多账号快速切换体验"],
            ["唯一性", "第一版使用 ownerUserId + mediaId/uri/dateTaken/size/displayName 组合去重；预留 photoHash，疑似重复时再计算", "避免只依赖 mediaId 导致重复或跨账号覆盖，同时避免全量大图哈希过慢"],
            ["删除检测", "预留 mediaStatus = available/missing，不直接物理删除地图记录", "系统相册删除不应立刻造成不可恢复的数据丢失"],
            ["云同步预留", "预留 remoteId、syncStatus、isLocalOnly、photoHash 字段", "后续做云端照片库、仅本地照片和冲突处理时不用重构表结构"],
        ],
        [1700, 4700, 2600],
    )

    add_heading(doc, "阶段 2.5 开发步骤", 3)
    add_numbered(
        doc,
        [
            "扩展 UserSessionStore，稳定暴露当前登录用户 userId，并保证登录流程按“保存 token/userId -> 更新全局当前用户 -> 启动同步 -> 刷新 UI”的顺序执行。",
            "修改 PhotoEntity 和 Room 版本，新增 ownerUserId，并预留 remoteId、syncStatus、isLocalOnly、mediaStatus、photoHash 等云同步字段。",
            "编写 Room 迁移脚本：旧照片 ownerUserId 设为 null，绝不自动归属给第一个登录账号。",
            "修改 PhotoDao：所有照片查询、统计、插入、去重、删除都必须带 ownerUserId；未登录不允许查询账号照片。",
            "修改 PhotoRepository 和 MediaStorePhotoImporter：系统相册同步、EXIF 读取、近时刻定位补点、CameraX 拍照保存都必须传入当前 userId。",
            "给同步任务增加 activeUserId、Job 取消和写入前校验；退出登录或切换账号时取消 observer、协程和未完成写入。",
            "登录后检测未归属旧照片和当前账号首次导入状态，显示确认弹窗；用户选择暂不处理时不展示未归属照片，但保留数据。",
            "退出登录时弹出隐私选项：保留本机缓存或清除当前账号本地数据；清除只删除当前 userId 的 Room 记录和缩略图缓存。",
            "修改 MainViewModel：增加 setActiveUser(userId)、clearUserData()，确保旧账号 flow、marker、selectedPhotoGroup、error 状态被清理。",
            "完成 A/B 多账号切换验收，并用数据库检查 ownerUserId、未归属旧数据和当前账号数据是否符合预期。",
        ],
    )

    doc.add_page_break()
    add_heading(doc, "阶段 2.5 风险控制清单", 3)
    add_table(
        doc,
        ["风险等级", "风险", "必须采用的控制措施"],
        [
            ["高", "旧数据被错误归属", "旧数据 ownerUserId = null；用户确认后才归属；暂不处理则继续保留 null"],
            ["高", "同步期间切换账号导致串号", "同步 Job 绑定 activeUserId；退出/切换立刻取消；每批写入校验当前 userId"],
            ["高", "退出后本地仍残留敏感照片位置", "提供清除当前账号本地数据选项；删除只按 ownerUserId 执行"],
            ["高", "登录成功和同步启动之间发生竞态", "保存 userId/token 完成后才启动同步；所有写入口拒绝 null userId"],
            ["中", "同一照片重复导入或跨账号覆盖", "组合去重，预留 photoHash，疑似重复时再计算内容哈希"],
            ["中", "切换账号后旧数据流仍在运行", "ViewModel 使用 viewModelScope 管理协程；clearUserData 取消旧 flow 和 observer"],
            ["中", "账号注销后本地数据未清理", "预留 deleteLocalDataByUserId(userId)，注销成功后立即调用"],
            ["低", "部分照片只想本地可见", "预留 isLocalOnly 字段，云同步阶段按该字段跳过上传"],
            ["低", "系统相册照片被删除", "预留 mediaStatus，不做不可逆删除，后续做缺失照片管理"],
            ["低", "Android 多系统用户场景", "预留 deviceUserScope，后续可与 ownerUserId 共同区分系统用户"],
        ],
        [1300, 2800, 4900],
    )


def add_footer(section) -> None:
    footer = section.footer
    p = footer.paragraphs[0]
    p.clear()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("留迹账号系统与社群功能开发计划")
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(8.5)
    r.font.color.rgb = RGBColor.from_string(COLORS["muted"])


def configure_styles(doc: Document) -> None:
    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Microsoft YaHei"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    normal.font.size = Pt(10.5)
    normal.font.color.rgb = RGBColor.from_string(COLORS["text"])
    for style_name in ("List Bullet", "List Number"):
        style = styles[style_name]
        style.font.name = "Microsoft YaHei"
        style._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        style.font.size = Pt(10.2)


def main() -> None:
    doc = Document()
    configure_styles(doc)
    section = doc.sections[0]
    section.top_margin = Cm(1.7)
    section.bottom_margin = Cm(1.7)
    section.left_margin = Cm(1.65)
    section.right_margin = Cm(1.65)
    add_footer(section)

    add_title(
        doc,
        "留迹账号系统与社群功能开发计划",
        "最终版：本地优先开发，云端标准架构，分阶段验收",
    )
    add_meta_table(doc)
    add_callout(
        doc,
        "最终结论",
        "账号注册登录和社群功能建议先在本地开发测试，但从第一天就按正式云端后端架构来写。Android App 只调用 HTTPS API，不直接连接数据库；数据库、短信、微信、QQ、对象存储都通过后端服务统一管理。核心链路本地跑通后，再部署到云服务器联调真实短信与第三方登录。",
        COLORS["soft_blue"],
    )

    add_heading(doc, "1. 项目当前基础", 1)
    add_body(
        doc,
        "当前 Android App 已具备地图相册的核心产品雏形：高德地图展示、系统相册自动同步、照片点位聚合、CameraX 拍照、前台持续定位、启动页、基础登录 UI 和五栏主界面。接下来账号系统和社群功能不应继续使用本地模拟数据，而应建立独立后端与数据库。",
    )
    add_table(
        doc,
        ["能力", "当前状态", "后续关系"],
        [
            ["地图相册", "已接入高德地图 SDK，照片可按位置打点并聚合查看", "社群可复用照片、位置、用户资料"],
            ["定位", "已升级为前台持续定位并缓存上次成功位置", "后续可支撑轨迹、附近动态和照片补点"],
            ["登录 UI", "已有手机号、微信、QQ、绑定手机号页面", "需要替换为真实后端账号接口"],
            ["数据层", "本地 Room 存照片数据", "账号与社群数据迁移到服务端数据库"],
        ],
        [1900, 3900, 3200],
    )

    add_heading(doc, "2. 总体架构原则", 1)
    add_body(doc, "本阶段采用“本地优先、云端同构”的工程策略。本地开发不是玩具架构，而是完整模拟云端的后端、数据库、迁移、接口文档和对象存储。")
    add_table(
        doc,
        ["原则", "要求", "原因"],
        [
            ["App 不直连数据库", "Android 只通过 HTTPS API 调用后端", "保护数据库账号和业务规则，避免后期推倒重写"],
            ["本地云端同构", "本地和云端使用同一 Dockerfile、docker-compose、数据库版本、时区和字符集", "避免上线后环境不一致导致崩溃"],
            ["迁移优先", "所有表结构通过 Flyway 迁移脚本创建和修改", "开发期频繁改表时不丢历史测试数据"],
            ["外部服务后置", "短信、微信、QQ 先模拟，核心业务跑通后再接真实服务", "降低早期开发阻塞和第三方审核风险"],
            ["分页和限流从第一天做", "帖子、评论、消息列表均分页；验证码和发帖限制频率", "避免社群功能一上线就性能和安全失控"],
        ],
        [1800, 4000, 3200],
    )

    add_heading(doc, "3. 推荐技术栈", 1)
    add_table(
        doc,
        ["组件", "推荐方案", "说明"],
        [
            ["后端框架", "Ktor", "纯 Kotlin 技术栈，和 Android 语言统一，轻量，适合当前团队节奏"],
            ["数据库", "PostgreSQL", "支持 JSON、数组、全文索引扩展，适合社群与地理元数据扩展"],
            ["数据库迁移", "Flyway", "简单、稳定、可审计，适合从第一张表开始管理版本"],
            ["数据库访问", "Exposed / SQL DSL", "Kotlin 生态常用方案，配合 HikariCP 连接池"],
            ["接口文档", "OpenAPI / Swagger", "让 Android 调接口时有明确参数、返回值和错误格式"],
            ["本地环境", "Docker Compose", "一键启动后端、PostgreSQL、MinIO，保持云端同构"],
            ["图片存储", "本地 MinIO，云端 OSS/COS", "帖子图片、头像、社区图片不存数据库，只存 URL 和元数据"],
            ["短信服务", "阿里云短信 / 腾讯云短信", "只能由后端调用，Android 不能保存 AccessKey"],
            ["缓存层", "Redis 预留", "第一版可不启用，但架构上预留验证码、限流、热榜缓存位置"],
        ],
        [1700, 2600, 4700],
    )

    add_heading(doc, "4. 目标系统模块", 1)
    add_bullets(
        doc,
        [
            "账号模块：手机号验证码注册/登录、微信/QQ 第三方账号绑定手机号、登录态管理、退出登录。",
            "用户资料模块：昵称、头像、简介、地区、统计数据、个人主页。",
            "社群模块：发帖、图片、帖子列表、帖子详情、评论、点赞、取消点赞、分页加载。",
            "内容安全最小集：删除自己的内容、举报、后台删除预留字段、发帖频率限制、图片大小限制。",
            "部署模块：Docker 化、本地和云端环境一致、HTTPS、域名、数据库备份、日志查看。",
        ],
    )

    add_heading(doc, "5. 数据库初始设计", 1)
    add_table(
        doc,
        ["表名", "用途", "关键字段"],
        [
            ["users", "账号主体", "id、phone、status、created_at、updated_at"],
            ["user_profiles", "用户资料", "user_id、nickname、avatar_url、bio、region、stats"],
            ["phone_verification_codes", "验证码记录", "phone、code_hash、scene、expires_at、used_at、attempt_count"],
            ["oauth_accounts", "微信/QQ 账号绑定", "provider、provider_user_id、union_id、user_id、bound_phone"],
            ["user_sessions", "Refresh Token / 设备会话", "user_id、refresh_token_hash、device_id、expires_at、revoked_at"],
            ["posts", "社群帖子", "id、author_id、content、visibility、location、created_at、deleted_at"],
            ["post_images", "帖子图片", "post_id、url、width、height、sort_order"],
            ["comments", "评论", "post_id、author_id、parent_id、content、created_at、deleted_at"],
            ["likes", "点赞记录", "target_type、target_id、user_id、created_at"],
            ["content_reports", "举报记录", "target_type、target_id、reporter_id、reason、status"],
        ],
        [1900, 2400, 4700],
    )
    add_callout(
        doc,
        "设计约束",
        "图片、头像和帖子媒体文件不进入数据库。数据库只保存 URL、尺寸、排序和归属关系。这样后期切换到阿里云 OSS 或腾讯云 COS 时，业务表结构基本不用变。",
        COLORS["soft_green"],
    )

    doc.add_page_break()
    add_heading(doc, "6. 接口设计范围", 1)
    add_table(
        doc,
        ["模块", "接口", "说明"],
        [
            ["认证", "POST /auth/sms/send", "发送验证码，开发期返回或日志打印模拟验证码"],
            ["认证", "POST /auth/phone/login", "手机号验证码注册/登录一体；首次通过即创建账号"],
            ["认证", "POST /auth/refresh", "用 Refresh Token 换新的 Access Token"],
            ["认证", "POST /auth/logout", "撤销当前设备会话"],
            ["第三方", "POST /auth/oauth/mock", "开发期模拟微信/QQ 授权成功"],
            ["第三方", "POST /auth/oauth/bind-phone", "第三方账号绑定手机号后完成注册/登录"],
            ["用户", "GET /users/me", "获取当前用户资料"],
            ["用户", "PATCH /users/me", "修改昵称、头像、简介等资料"],
            ["社群", "POST /posts", "发布文字和图片帖子"],
            ["社群", "GET /posts?page=&size=", "分页获取帖子流"],
            ["社群", "GET /posts/{id}", "帖子详情"],
            ["社群", "POST /posts/{id}/comments", "发表评论"],
            ["社群", "GET /posts/{id}/comments", "分页获取评论"],
            ["社群", "POST /likes / DELETE /likes", "点赞或取消点赞帖子/评论"],
            ["安全", "POST /reports", "举报帖子或评论"],
        ],
        [1300, 3300, 4400],
    )

    add_heading(doc, "7. Token 与安全策略", 1)
    add_bullets(
        doc,
        [
            "Access Token 有效期 2 小时，只存用户 ID、会话 ID、过期时间和必要权限，不存手机号等敏感信息。",
            "Refresh Token 有效期 7 天，后端只保存哈希值；退出登录时撤销对应 session。",
            "所有正式环境接口必须使用 HTTPS；Android 端不得保存短信服务 AccessKey、微信 Secret、QQ Secret。",
            "验证码有效期建议 5 分钟，同一手机号、同一设备、同一 IP 需要限流。",
            "统一 JSON 错误格式，避免 Android 根据杂乱错误字符串写逻辑。",
        ],
    )
    add_callout(
        doc,
        "第一版安全取舍",
        "Access Token 黑名单可以等 Redis 引入后再做。第一版优先实现 session 撤销、refresh token 哈希存储、退出登录清除本地 token 和后端 session 失效。",
        COLORS["soft_orange"],
    )

    doc.add_page_break()
    add_heading(doc, "8. 分阶段开发计划与验收标准", 1)

    stages = [
        (
            "阶段 0：后端基础设施搭建（预计 1-2 天）",
            [
                "在当前项目旁建立 backend 服务目录，Ktor 项目可本地启动。",
                "执行 docker-compose up 可一键启动后端、PostgreSQL 和本地对象存储 MinIO。",
                "数据库表通过 Flyway 迁移脚本创建，没有任何手动建表步骤。",
                "后端提供 /health 接口，返回服务状态、数据库连接状态。",
                "本地和云端使用同一 Dockerfile、docker-compose 基础配置和 .env 模板。",
                "接口返回统一 JSON 格式，包含 code、message、data、requestId。",
                "Swagger/OpenAPI 页面可以访问，并展示基础接口。",
            ],
        ),
        (
            "阶段 1：账号系统后端本地跑通（预计 3-5 天）",
            [
                "手机号验证码发送接口可用，开发期可在日志或调试响应中看到验证码。",
                "手机号验证码注册/登录一体流程可用：未注册则创建账号，已注册则登录。",
                "微信/QQ 模拟授权流程可用，第三方账号必须绑定手机号后才能完成登录。",
                "Access Token、Refresh Token、用户 session 表可正常创建、刷新和撤销。",
                "退出登录后，当前 Refresh Token 失效，不能再刷新登录态。",
                "验证码错误、过期、频繁发送、手机号格式错误均返回明确错误码。",
                "所有账号接口可通过 Postman/Swagger 验证。",
            ],
        ),
        (
            "阶段 2：Android 对接后端登录（预计 2-3 天）",
            [
                "App 启动时检查本地 token，已登录直接进入主界面，未登录进入登录页。",
                "手机号获取验证码、注册、登录接口调用真实后端，不再只用本地模拟。",
                "Token 安全保存到 Android 本地，退出登录时同时清除本地 token 和后端 session。",
                "所有需要登录的网络请求自动携带 Access Token。",
                "Access Token 过期时自动调用 refresh 接口，用户无感知续期。",
                "网络错误、服务器错误、验证码错误均有友好提示，不出现崩溃或空白页。",
                "微信/QQ 按钮先走模拟授权，再进入绑定手机号页并完成后端登录。",
            ],
        ),
        (
            "阶段 2.5：账号数据隔离与本地照片归属（预计 3-5 天）",
            [
                "Room 照片表新增 ownerUserId，并预留 remoteId、syncStatus、isLocalOnly、mediaStatus、photoHash 等后续云同步字段。",
                "旧照片迁移后 ownerUserId 保持 null，不自动归属给第一个登录账号；用户确认后才批量归属当前账号。",
                "新账号首次登录时，不自动导入整机相册；必须提示用户是否将本机照片导入当前账号。",
                "地图页、照片统计、系统相册同步、CameraX 拍照保存均只读写当前 ownerUserId 的照片数据。",
                "退出登录或切换账号时，立即取消相册监听、同步 Job 和旧账号数据流，并清空照片列表、地图 marker 和详情弹窗。",
                "同步任务每批写入前校验 activeUserId；若当前登录账号已变化，任务必须停止并丢弃本批写入。",
                "退出登录时提供“保留本机缓存/清除当前账号本地数据”选项；清除操作只删除当前 userId 的本地照片记录和缓存。",
                "照片去重不只依赖 mediaId；第一版使用 ownerUserId + mediaId/uri/dateTaken/size/displayName 组合去重，并预留 photoHash。",
                "未登录状态下不启动照片查询、相册同步、ContentObserver 和拍照保存入库。",
                "A/B 多账号验收通过：A 看不到 B 的照片，B 看不到 A 的照片，重新登录各自账号后数据恢复正确。",
            ],
        ),
        (
            "阶段 3：社群后端本地跑通（预计 5-7 天）",
            [
                "用户可以通过接口发布文字帖子，帖子写入数据库。",
                "帖子图片上传到本地 MinIO，数据库只保存图片 URL 和元数据。",
                "帖子列表支持分页查询，绝不一次性返回全部数据。",
                "帖子详情接口返回作者信息、图片、点赞状态、评论摘要。",
                "评论支持分页加载，支持一级评论，parent_id 字段预留回复扩展。",
                "帖子和评论支持点赞 / 取消点赞，同一用户不能重复点赞。",
                "帖子、评论、点赞、举报接口均需要登录态校验。",
                "删除字段使用软删除 deleted_at，避免误删数据无法恢复。",
            ],
        ),
        (
            "阶段 4：Android 社群页面接入（预计 5-7 天）",
            [
                "App 内新增社群入口或复用现有消息/首页入口，页面数据全部来自后端。",
                "帖子列表支持下拉刷新、上拉加载更多和空状态展示。",
                "用户可以发布带文字和图片的帖子，发布成功后列表刷新。",
                "帖子详情页可查看图片、正文、作者、点赞数、评论列表。",
                "用户可以发表评论、点赞和取消点赞，状态能实时反映到 UI。",
                "其他用户资料页可打开，显示头像、昵称、简介和基本统计。",
                "断网、接口失败、加载中、空数据都有明确 UI 状态。",
            ],
        ),
        (
            "阶段 5：云端部署与真实服务联调（预计 2-4 天）",
            [
                "后端和数据库成功部署到阿里云 ECS 或腾讯云 CVM。",
                "域名解析完成，HTTPS 证书配置正常，Android 调用 HTTPS 接口成功。",
                "云端使用 Docker Compose 启动服务，和本地部署方式保持一致。",
                "真实短信验证码发送和校验正常，短信签名和模板通过审核。",
                "微信开放平台、QQ 互联配置完成，真实授权流程可以跑通。",
                "数据库自动备份策略配置完成，至少保留最近 7 天备份。",
                "服务日志可查看，接口错误可通过 requestId 追踪。",
            ],
        ),
        (
            "阶段 6：稳定性与上线前加固（预计 2-3 天）",
            [
                "验证码、登录、发帖、评论、点赞均有限流策略或预留限流入口。",
                "图片上传限制格式、大小和数量，超限时返回明确错误。",
                "敏感配置全部来自环境变量，不写入代码仓库和 Android 客户端。",
                "数据库迁移可在空库和已有测试库上重复验证。",
                "执行一次备份恢复演练，确认数据库可恢复。",
                "Android 端完成登录、发帖、评论、退出登录的完整回归测试。",
                "整理部署文档、接口文档和本地启动文档。",
            ],
        ),
    ]

    for index, (title, checks) in enumerate(stages):
        if index > 0:
            doc.add_page_break()
        add_heading(doc, title, 2)
        add_acceptance(doc, checks)
        if title.startswith("阶段 2.5"):
            add_stage_25_detail(doc)

    doc.add_page_break()
    add_heading(doc, "9. 风险预警与规避方案", 1)
    add_table(
        doc,
        ["风险", "表现", "规避方案"],
        [
            ["环境不一致", "本地正常，云端数据库连接、端口、权限或依赖报错", "从第一天使用 Docker Compose 和统一 .env 模板；本地云端同一镜像"],
            ["表结构反复修改", "删表重建导致测试数据丢失，线上手动改表不可追踪", "所有变更写 Flyway 脚本；保留种子数据；禁止生产手动改表"],
            ["Token 安全漏洞", "Token 被盗、退出登录后仍可刷新、JWT 存敏感信息", "短期 Access Token + 哈希 Refresh Token + session 撤销 + HTTPS"],
            ["第三方登录卡审核", "微信/QQ 开发者账号、签名、包名、回调地址不匹配", "提前申请账号；本地先模拟；云端测试环境单独联调"],
            ["社群性能问题", "帖子和评论数据稍多后加载慢", "列表全分页；统计字段单独存；复杂热榜后期加 Redis"],
            ["图片存储失控", "图片塞数据库或本地路径不可迁移", "本地 MinIO，云端 OSS/COS；数据库只存 URL 和元数据"],
            ["内容安全风险", "用户可发布不当内容但无法处理", "第一版预留举报、软删除、发帖频率限制和后台处理字段"],
            ["短信服务误用", "AccessKey 放入 Android 被反编译泄露", "短信只能由后端调用；App 只调用后端发码接口"],
            ["账号照片串号", "A/B 账号切换后照片点位、同步任务或本地缓存互相污染", "阶段 2.5 强制 ownerUserId、同步 Job 取消、旧数据确认归属和退出清理选项"],
            ["系统相册导入越界", "新账号登录后悄悄导入整台手机照片，造成隐私边界不清", "新账号首次导入必须弹窗确认；未确认前不展示或写入账号照片库"],
        ],
        [1900, 3300, 3800],
    )

    doc.add_page_break()
    add_heading(doc, "10. 推荐时间表", 1)
    add_table(
        doc,
        ["时间", "目标", "产出"],
        [
            ["第 1-2 天", "后端基础设施", "Ktor 服务、容器编排、PostgreSQL、迁移脚本、接口文档"],
            ["第 3-7 天", "账号系统后端", "手机号注册登录、第三方模拟绑定、Token/session"],
            ["第 8-10 天", "Android 登录接入", "真实 API 登录、token 保存刷新、退出登录"],
            ["第 11-15 天", "账号照片数据隔离", "ownerUserId、旧数据确认归属、相册导入授权、多账号切换验收"],
            ["第 16-22 天", "社群后端与 Android 接入", "发帖、图片、列表、评论、点赞、个人资料"],
            ["第 23-26 天", "云端部署联调", "HTTPS、真实短信、微信/QQ、备份、日志"],
            ["第 27 天以后", "打磨与扩展", "时间轴、轨迹、云相册、AI 标签、内容审核后台"],
        ],
        [1700, 2800, 4500],
    )

    add_heading(doc, "11. 立即执行清单", 1)
    add_numbered(
        doc,
        [
            "在当前项目根目录旁或项目内创建 backend 服务目录，初始化 Ktor 项目。",
            "新增 docker-compose.yml，包含 backend、postgres、minio 三个服务。",
            "编写第一版 Flyway 迁移：users、user_profiles、phone_verification_codes、oauth_accounts、user_sessions。",
            "实现统一响应格式、统一异常处理、requestId 日志。",
            "实现 /health、/auth/sms/send、/auth/phone/login、/auth/refresh、/auth/logout。",
            "Android 端保留现有登录 UI，把本地模拟逻辑替换为后端 API 调用。",
            "进入社群前，先完成阶段 2.5：本地照片必须按 ownerUserId 隔离，旧照片归属必须经用户确认。",
            "阶段 2.5 验收通过后，再开始社群帖子与评论模块。",
        ],
    )

    add_callout(
        doc,
        "执行纪律",
        "每个阶段完成后先按验收标准逐条打勾，再进入下一阶段。不要在账号系统没稳定前同时推进真实短信、微信、QQ 和社群大功能；这样可以避免问题混在一起，排查成本指数级上升。",
        COLORS["soft_red"],
    )

    doc.add_section(WD_SECTION.NEW_PAGE)
    add_footer(doc.sections[-1])
    add_heading(doc, "附录：统一接口响应建议", 1)
    add_table(
        doc,
        ["字段", "类型", "说明"],
        [
            ["code", "string", "业务错误码，如 OK、验证码错误、Token 过期"],
            ["message", "string", "给开发者和用户提示使用的简短信息"],
            ["data", "object/null", "接口成功时返回的数据主体"],
            ["requestId", "string", "用于日志追踪和问题定位"],
            ["timestamp", "string", "服务端响应时间"],
        ],
        [1800, 1600, 5600],
    )
    add_body(doc, "示例：")
    p = doc.add_paragraph()
    p.paragraph_format.left_indent = Cm(0.6)
    p.paragraph_format.line_spacing = 1.05
    r = p.add_run(
        '{\n'
        '  "code": "OK",\n'
        '  "message": "success",\n'
        '  "data": { "accessToken": "...", "refreshToken": "..." },\n'
        '  "requestId": "req_20260501_001",\n'
        '  "timestamp": "2026-05-01T10:00:00+08:00"\n'
        '}'
    )
    r.font.name = "Consolas"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Consolas")
    r.font.size = Pt(9.2)
    r.font.color.rgb = RGBColor.from_string(COLORS["primary_dark"])

    add_heading(doc, "附录：本地开发环境建议", 1)
    add_table(
        doc,
        ["服务", "本地端口", "说明"],
        [
            ["backend", "8080", "Ktor API 服务"],
            ["postgres", "5432", "本地 PostgreSQL 数据库"],
            ["minio", "9000 / 9001", "本地对象存储和管理控制台"],
            ["swagger", "8080/docs", "接口文档页面"],
        ],
        [2200, 1800, 5000],
    )

    OUT.parent.mkdir(parents=True, exist_ok=True)
    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    main()
