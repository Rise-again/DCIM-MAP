from __future__ import annotations

from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_ALIGN_VERTICAL, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor


OUTPUT = Path(__file__).with_name("ContentOps后台管理系统开发行动指南_内部版_20260521.docx")
HR_OUTPUT = Path(__file__).with_name("ContentOps后台管理系统项目展示_HR版_20260521.docx")

COLORS = {
    "ink": RGBColor(24, 32, 45),
    "muted": RGBColor(82, 96, 116),
    "blue": RGBColor(28, 82, 162),
    "blue_dark": RGBColor(12, 48, 102),
    "blue_soft": "EAF2FF",
    "green_soft": "EAF7EF",
    "yellow_soft": "FFF7DF",
    "red_soft": "FFF0F0",
    "gray_soft": "F6F8FB",
    "line": "D9E2F1",
}


def set_cell_shading(cell, fill: str) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_border(cell, color: str = "D9E2F1") -> None:
    tc = cell._tc
    tc_pr = tc.get_or_add_tcPr()
    borders = tc_pr.first_child_found_in("w:tcBorders")
    if borders is None:
        borders = OxmlElement("w:tcBorders")
        tc_pr.append(borders)
    for edge in ("top", "left", "bottom", "right"):
        tag = f"w:{edge}"
        element = borders.find(qn(tag))
        if element is None:
            element = OxmlElement(tag)
            borders.append(element)
        element.set(qn("w:val"), "single")
        element.set(qn("w:sz"), "6")
        element.set(qn("w:space"), "0")
        element.set(qn("w:color"), color)


def set_cell_text(cell, text: str, bold: bool = False, color=COLORS["ink"], size: int = 10) -> None:
    cell.text = ""
    paragraph = cell.paragraphs[0]
    paragraph.alignment = WD_ALIGN_PARAGRAPH.LEFT
    run = paragraph.add_run(text)
    run.bold = bold
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(size)
    run.font.color.rgb = color
    cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER


def set_paragraph_font(paragraph, size: int = 10, color=COLORS["ink"], bold: bool = False) -> None:
    for run in paragraph.runs:
        run.font.name = "Microsoft YaHei"
        run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        run.font.size = Pt(size)
        run.font.color.rgb = color
        run.bold = bold


def add_heading(doc: Document, text: str, level: int = 1):
    paragraph = doc.add_heading(text, level=level)
    set_paragraph_font(paragraph, 18 if level == 1 else 13, COLORS["blue_dark"], True)
    paragraph.paragraph_format.space_before = Pt(10 if level == 1 else 6)
    paragraph.paragraph_format.space_after = Pt(4)
    return paragraph


def add_body(doc: Document, text: str, style: str | None = None):
    paragraph = doc.add_paragraph(style=style)
    paragraph.paragraph_format.line_spacing = 1.25
    paragraph.paragraph_format.space_after = Pt(4)
    run = paragraph.add_run(text)
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(10)
    run.font.color.rgb = COLORS["ink"]
    return paragraph


def add_bullets(doc: Document, items: list[str], numbered: bool = False) -> None:
    style = "List Number" if numbered else "List Bullet"
    for item in items:
        paragraph = doc.add_paragraph(style=style)
        paragraph.paragraph_format.line_spacing = 1.18
        paragraph.paragraph_format.space_after = Pt(2)
        run = paragraph.add_run(item)
        run.font.name = "Microsoft YaHei"
        run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        run.font.size = Pt(9.5)
        run.font.color.rgb = COLORS["ink"]


def add_note_box(doc: Document, title: str, body: str, fill: str = "EAF2FF") -> None:
    table = doc.add_table(rows=2, cols=1)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = True
    for row in table.rows:
        for cell in row.cells:
            set_cell_border(cell, COLORS["line"])
            set_cell_shading(cell, fill)
    set_cell_text(table.cell(0, 0), title, bold=True, color=COLORS["blue_dark"], size=10)
    set_cell_text(table.cell(1, 0), body, color=COLORS["ink"], size=9)
    doc.add_paragraph()


def add_table(doc: Document, headers: list[str], rows: list[list[str]], widths: list[float] | None = None):
    table = doc.add_table(rows=1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.style = "Table Grid"
    hdr = table.rows[0].cells
    for idx, header in enumerate(headers):
        set_cell_shading(hdr[idx], "DCEBFF")
        set_cell_border(hdr[idx], "AFC7EF")
        set_cell_text(hdr[idx], header, bold=True, color=COLORS["blue_dark"], size=9.5)
        if widths:
            hdr[idx].width = Cm(widths[idx])
    for row in rows:
        cells = table.add_row().cells
        for idx, value in enumerate(row):
            set_cell_border(cells[idx], COLORS["line"])
            set_cell_text(cells[idx], value, size=9)
            if widths:
                cells[idx].width = Cm(widths[idx])
    doc.add_paragraph()
    return table


def add_code_block(doc: Document, lines: list[str]) -> None:
    table = doc.add_table(rows=1, cols=1)
    cell = table.cell(0, 0)
    set_cell_shading(cell, "F4F6FA")
    set_cell_border(cell, "CAD5E6")
    cell.text = ""
    paragraph = cell.paragraphs[0]
    for index, line in enumerate(lines):
        if index:
            paragraph.add_run("\n")
        run = paragraph.add_run(line)
        run.font.name = "Consolas"
        run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        run.font.size = Pt(8.5)
        run.font.color.rgb = COLORS["ink"]
    doc.add_paragraph()


def add_footer(section, text: str) -> None:
    footer = section.footer.paragraphs[0]
    footer.clear()
    footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = footer.add_run(text)
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(8)
    run.font.color.rgb = COLORS["muted"]


def configure_document(doc: Document, footer_text: str) -> None:
    section = doc.sections[0]
    section.page_width = Cm(21)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(1.8)
    section.bottom_margin = Cm(1.6)
    section.left_margin = Cm(1.7)
    section.right_margin = Cm(1.7)
    add_footer(section, footer_text)

    styles = doc.styles
    for style_name in ["Normal", "List Bullet", "List Number"]:
        style = styles[style_name]
        style.font.name = "Microsoft YaHei"
        style._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        style.font.size = Pt(10)


def add_cover(doc: Document) -> None:
    for _ in range(3):
        doc.add_paragraph()
    title = doc.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = title.add_run("ContentOps Console\n后台管理系统开发行动指南")
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(24)
    run.font.bold = True
    run.font.color.rgb = COLORS["blue_dark"]

    subtitle = doc.add_paragraph()
    subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = subtitle.add_run("面向快速交付、真实联调、云端部署与面试展示的根本遵循")
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(12)
    run.font.color.rgb = COLORS["muted"]

    doc.add_paragraph()
    table = doc.add_table(rows=4, cols=2)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    rows = [
        ("版本", "v1.0 / 2026-05-21"),
        ("项目外部口径", "通用内容运营管理后台 / UGC Admin Console"),
        ("核心目标", "极快完成可访问 URL，并沉淀为简历项目亮点"),
        ("执行原则", "小步闭环、默认脱敏、先展示价值、再扩展深度"),
    ]
    for row_idx, (key, value) in enumerate(rows):
        set_cell_border(table.cell(row_idx, 0))
        set_cell_border(table.cell(row_idx, 1))
        set_cell_shading(table.cell(row_idx, 0), "EAF2FF")
        set_cell_text(table.cell(row_idx, 0), key, True, COLORS["blue_dark"], 10)
        set_cell_text(table.cell(row_idx, 1), value, False, COLORS["ink"], 10)

    doc.add_page_break()


def add_executive_summary(doc: Document) -> None:
    add_heading(doc, "1. 总体定位", 1)
    add_body(
        doc,
        "本项目不直接暴露原 App 的创意和业务细节，而是包装为一个通用内容平台的运营管理后台。"
        "它面向 HR 和面试官展示的是：前端工程能力、TypeScript 业务建模、Node.js BFF、真实后端联调、"
        "云服务器部署、权限与安全意识、以及可交付的工程闭环。",
    )
    add_note_box(
        doc,
        "一句话目标",
        "用最短时间做出一个可访问、可演示、可写进简历的管理后台：页面完整、数据可信、接口结构清晰、部署路径可复现。",
        "EAF7EF",
    )
    add_table(
        doc,
        ["维度", "决策", "原因"],
        [
            ["项目名", "ContentOps Console", "通用、脱敏、适合面试展示，不暴露真实产品 idea。"],
            ["技术栈", "React + TypeScript + Vite + Node.js/Express", "覆盖 JD 中 JS/TS/HTML/CSS/Node.js，同时开发速度快。"],
            ["数据模式", "Mock 优先，Real 后接", "先保证 HR 可看，再逐步接真实接口，降低失败风险。"],
            ["真实联调", "第一阶段只接 /health 等安全读接口", "证明能连服务器后端，同时避免误改真实数据。"],
            ["部署方式", "前端静态资源 + Node BFF + Nginx 反代", "路径清晰、上线快、便于手机和电脑直接访问。"],
        ],
        [3.2, 5.8, 8.0],
    )

    add_heading(doc, "2. 不暴露真实创意的命名映射", 1)
    add_table(
        doc,
        ["内部真实能力", "对外展示口径", "说明"],
        [
            ["照片 / 媒体资源", "内容记录 / 媒体资产", "只讲通用 UGC 内容，不讲生活地图。"],
            ["社区动态 / 帖子", "内容列表 / 审核队列", "突出内容治理和运营后台能力。"],
            ["举报", "风险工单 / 举报处理", "可以作为高价值业务模块展示。"],
            ["对象存储 MinIO", "媒体存储服务", "讲工程方案，不暴露具体业务。"],
            ["/health 健康检查", "系统探针 / 服务可用性监控", "最适合作为真实联调入口。"],
            ["留迹 App", "通用内容平台 / UGC 平台", "简历和演示中统一使用脱敏名称。"],
        ],
        [4.0, 5.0, 8.0],
    )


def add_scope(doc: Document) -> None:
    add_heading(doc, "3. 第一版范围边界", 1)
    add_body(doc, "第一版的关键不是功能数量，而是可信、完整、能访问。所有入口必须满足：真实可用、明确建设中、或明确演示样例，不能伪装。")
    add_table(
        doc,
        ["必须完成", "可以延后", "明确不做"],
        [
            [
                "登录页、仪表盘、内容管理、举报处理、用户管理、系统健康、基础布局",
                "审计日志详情、复杂筛选、批量操作、导出报表",
                "真实封禁、真实删除、复杂权限、真实聊天、假商城、大屏炫技",
            ],
            [
                "Mock/Real 双模式、脱敏数据、BFF 代理、部署说明",
                "RN 小型壳工程、Flutter 对比文档、E2E 自动化",
                "把后端密钥写入前端、在 HR 页面暴露真实业务名或服务器敏感信息",
            ],
        ],
        [6.0, 5.8, 6.0],
    )
    add_note_box(
        doc,
        "范围控制原则",
        "如果一个功能不能在 30 分钟内稳定完成并验收，就先降级为只读、Mock 或建设中说明。当前阶段要赢在速度、稳定和可信。",
        "FFF7DF",
    )


def add_architecture(doc: Document) -> None:
    add_heading(doc, "4. 技术架构", 1)
    add_body(doc, "架构采用前端管理台、Node.js BFF、真实后端服务三层。BFF 是安全隔离层：前端永远不直接保存后端密钥。")
    add_code_block(
        doc,
        [
            "Browser / HR Demo",
            "  -> React + TypeScript Admin Web",
            "      -> API Adapter",
            "          -> Mock Mode: redacted local demo data",
            "          -> Real Mode: Node.js / Express BFF",
            "              -> Existing Ktor Backend (/health first, admin APIs later)",
            "              -> PostgreSQL / MinIO remain behind backend boundary",
        ],
    )
    add_table(
        doc,
        ["层级", "建议技术", "职责", "验收标准"],
        [
            ["Admin Web", "React + TS + Vite + CSS", "页面、交互、状态展示、Mock/Real 切换", "本地 3001 可打开，页面无崩溃。"],
            ["BFF", "Node.js + Express", "统一鉴权、代理真实后端、隐藏密钥、聚合数据", "本地 3002 /api/health 正常返回。"],
            ["Backend", "现有 Ktor 服务", "登录、内容、对象存储、健康检查等已有能力", "云端 /health 返回 database/objectStorage up。"],
            ["Deploy", "Nginx + Docker/PM2", "静态资源和 BFF 对外访问", "公网 URL 可手机打开。"],
        ],
        [3.0, 4.0, 6.4, 4.3],
    )

    add_heading(doc, "5. 推荐目录结构", 1)
    add_code_block(
        doc,
        [
            "content-ops-console/",
            "  apps/admin-web/",
            "    src/app/              # 路由、布局、全局状态",
            "    src/pages/            # Dashboard, Content, Reports, Users, Health",
            "    src/components/       # Table, Card, Badge, EmptyState, Shell",
            "    src/services/         # apiClient, mockClient, realClient",
            "    src/mocks/            # 脱敏演示数据",
            "    src/styles/           # tokens.css, layout.css, pages.css",
            "  services/bff/",
            "    src/routes/           # auth, dashboard, content, reports, health",
            "    src/adapters/         # backend adapter, mock adapter",
            "    src/middleware/       # auth, error, audit",
            "    src/config/           # env config",
            "  packages/shared/",
            "    src/types.ts          # 前后端共享类型",
            "  docs/",
            "    ARCHITECTURE.md",
            "    DEPLOYMENT.md",
            "    INTERVIEW_NOTES.md",
        ],
    )


def add_implementation_steps(doc: Document) -> None:
    add_heading(doc, "6. 细小可控的实施步骤", 1)
    add_body(doc, "下面的步骤按“每一步都能验证”的方式拆分。不要跨太多步一起改，避免出错后不知道是哪一层出了问题。")
    rows = [
        [
            "1",
            "创建项目骨架",
            "建立 content-ops-console 目录、apps/admin-web、services/bff、packages/shared、docs。",
            "目录存在，README 写明项目定位。",
            "不要先纠结 UI 细节。",
        ],
        [
            "2",
            "初始化前端",
            "Vite + React + TypeScript，固定端口 3001，加入基础路由和 AppShell。",
            "http://localhost:3001 能打开。",
            "避免先引入复杂 UI 库。",
        ],
        [
            "3",
            "建立视觉基础",
            "写 CSS tokens：颜色、间距、圆角、阴影、表格、卡片、状态徽标。",
            "五个页面风格统一。",
            "真实 HTML/CSS 能力要体现。",
        ],
        [
            "4",
            "定义共享类型",
            "ContentItem、ReportTicket、AdminUser、HealthStatus、AuditLog。",
            "TS 无 any 泛滥，Mock 数据能按类型约束。",
            "类型字段统一脱敏命名。",
        ],
        [
            "5",
            "写 Mock 数据",
            "构造仪表盘、内容、举报、用户、健康状态样例。",
            "页面能独立展示完整业务闭环。",
            "所有样例标注为演示数据。",
        ],
        [
            "6",
            "搭建 Node BFF",
            "Express 提供 /api/health、/api/dashboard、/api/content 等接口。",
            "http://localhost:3002/api/health 返回 JSON。",
            "密钥只放 .env，不进前端。",
        ],
        [
            "7",
            "前端 API Adapter",
            "根据 VITE_API_MODE=mock|real 切换 mockClient / realClient。",
            "切换模式不改页面代码。",
            "先默认 mock，保证演示稳定。",
        ],
        [
            "8",
            "实现核心页面",
            "Dashboard、Content、Reports、Users、Health 五个页面先做只读和轻操作。",
            "导航切换稳定，页面无空白。",
            "危险操作全部二次确认或模拟。",
        ],
        [
            "9",
            "真实健康检查联调",
            "BFF 代理真实后端 /health，前端健康页展示状态。",
            "能看到 backend/database/objectStorage 状态。",
            "先不接真实删除/封禁。",
        ],
        [
            "10",
            "本地验收",
            "npm run lint、npm run build、手动点五个页面。",
            "构建成功，本地演示完整。",
            "失败先降级复杂功能。",
        ],
        [
            "11",
            "云端部署",
            "上传构建产物，Nginx 暴露 /ops-console/，BFF 暴露 /ops-api/。",
            "手机可访问公网 URL。",
            "保留旧服务和数据库，不做破坏性清理。",
        ],
        [
            "12",
            "面试材料收口",
            "截图、README、架构图、简历 bullet、演示账号说明。",
            "HR 点 URL 即可看到项目。",
            "不要暴露真实业务名和真实数据。",
        ],
    ]
    add_table(doc, ["步", "动作", "具体任务", "完成标志", "风险控制"], rows, [1.0, 2.4, 5.8, 4.6, 4.2])


def add_page_specs(doc: Document) -> None:
    add_heading(doc, "7. 页面规格", 1)
    add_table(
        doc,
        ["页面", "目标", "核心模块", "验收点"],
        [
            [
                "Login",
                "给 HR 一个正式入口，不暴露真实账号体系。",
                "项目名、演示账号提示、登录按钮、Mock/Real 环境标识。",
                "能登录进入后台；没有真实手机号、验证码、Token 暴露。",
            ],
            [
                "Dashboard",
                "30 秒内说明这是内容运营后台。",
                "关键指标、待处理举报、内容趋势、系统状态卡片。",
                "指标全部标注演示数据；真实健康状态可来自后端。",
            ],
            [
                "Content",
                "展示内容管理能力。",
                "内容表格、状态筛选、媒体预览占位、审核动作。",
                "审核动作可模拟；不真实删除线上数据。",
            ],
            [
                "Reports",
                "展示风险治理闭环。",
                "举报原因、优先级、处理状态、处理记录。",
                "处理按钮有确认和结果反馈。",
            ],
            [
                "Users",
                "展示用户管理和脱敏意识。",
                "用户列表、状态、注册时间、风险标签。",
                "手机号、ID、头像全部脱敏或样例化。",
            ],
            [
                "Health",
                "证明真实联调与部署能力。",
                "后端状态、数据库状态、对象存储状态、请求耗时。",
                "Real 模式下通过 BFF 读真实 /health。",
            ],
            [
                "Audit Logs",
                "如果时间允许，增强可信度。",
                "管理员动作、requestId、时间、结果。",
                "默认只读，可作为加分项，不阻塞上线。",
            ],
        ],
        [2.5, 4.0, 6.0, 5.0],
    )


def add_api_contract(doc: Document) -> None:
    add_heading(doc, "8. API 与环境变量", 1)
    add_body(doc, "接口先按 BFF 的抽象来设计，前端只认 /api/*。真实后端路径由 BFF 配置，后续后端怎么演进都不会影响前端页面。")
    add_table(
        doc,
        ["接口", "方法", "模式", "用途"],
        [
            ["/api/auth/login", "POST", "Mock/Real", "后台登录或演示登录。"],
            ["/api/auth/logout", "POST", "Mock/Real", "退出登录，清理本地会话。"],
            ["/api/health", "GET", "Real 优先", "代理真实后端 /health，展示系统状态。"],
            ["/api/dashboard", "GET", "Mock 优先", "返回仪表盘聚合指标。"],
            ["/api/content", "GET", "Mock 优先", "内容列表、筛选、分页。"],
            ["/api/content/:id/review", "PATCH", "Mock first", "模拟审核通过/驳回。"],
            ["/api/reports", "GET", "Mock 优先", "举报工单列表。"],
            ["/api/reports/:id/resolve", "PATCH", "Mock first", "模拟处理举报。"],
            ["/api/users", "GET", "Mock 优先", "用户管理列表。"],
            ["/api/audit-logs", "GET", "Mock 优先", "操作日志列表。"],
        ],
        [5.0, 2.0, 3.0, 7.0],
    )
    add_code_block(
        doc,
        [
            "# apps/admin-web/.env.local",
            "VITE_API_MODE=mock",
            "VITE_BFF_BASE_URL=http://localhost:3002",
            "",
            "# services/bff/.env",
            "PORT=3002",
            "REAL_BACKEND_BASE_URL=http://<server-ip>",
            "ADMIN_API_SECRET=<only-on-server>",
            "BFF_SESSION_SECRET=<random-long-secret>",
        ],
    )
    add_note_box(
        doc,
        "安全红线",
        "ADMIN_API_SECRET、数据库密码、对象存储密钥、JWT 签名密钥只能存在 BFF 或服务器环境变量，绝不能写入 React 前端代码、截图、README 或简历。",
        "FFF0F0",
    )


def add_deployment(doc: Document) -> None:
    add_heading(doc, "9. 云端部署路径", 1)
    add_body(doc, "部署优先采用不破坏现有服务的方式：前端走独立路径，BFF 走独立 API 前缀，现有后端和数据库不动。")
    add_table(
        doc,
        ["阶段", "动作", "命令/产物", "检查"],
        [
            ["构建前端", "在本地或服务器执行 build。", "admin-web/dist", "dist 内有 index.html 和 assets。"],
            ["部署静态资源", "Nginx 指向 /ops-console/。", "try_files $uri /ops-console/index.html", "公网可打开页面。"],
            ["启动 BFF", "Docker 或 PM2 启动 Node 服务。", "services/bff -> port 3002", "/ops-api/health 正常。"],
            ["反向代理", "Nginx /ops-api/ 转到 BFF。", "proxy_pass http://127.0.0.1:3002/api/", "前端 Real 模式能请求。"],
            ["验收 URL", "手机和电脑访问。", "http://<server-ip>/ops-console/", "页面、接口、刷新路由都正常。"],
        ],
        [2.8, 5.0, 5.2, 4.8],
    )
    add_note_box(
        doc,
        "回滚策略",
        "不要删除旧部署目录、旧 Docker volume 或现有后端服务。新后台只新增目录和反代路径；如果出问题，关闭 BFF 或移除 Nginx 新 location 即可回退。",
        "FFF7DF",
    )


def add_acceptance(doc: Document) -> None:
    add_heading(doc, "10. 验收清单", 1)
    add_table(
        doc,
        ["类别", "检查项", "通过标准"],
        [
            ["构建", "前端 npm run build", "无 TypeScript 编译错误，dist 生成。"],
            ["构建", "BFF npm run build 或 node 启动", "服务监听 3002，无启动报错。"],
            ["本地", "localhost:3001", "登录、导航、五个核心页面可访问。"],
            ["接口", "localhost:3002/api/health", "返回 JSON，包含 mode、backendStatus 或 mock 状态。"],
            ["真实联调", "健康页 Real 模式", "能显示后端、数据库、对象存储状态。"],
            ["脱敏", "页面内容", "无留迹、照片地图、真实手机号、真实 Token、真实密钥。"],
            ["部署", "公网 URL", "手机浏览器可访问，不跳搜索页，不白屏。"],
            ["可信度", "操作入口", "真实可用、演示样例、建设中三者标识清楚。"],
            ["简历", "项目描述", "包含 React/TS/Node/BFF/部署/安全，不夸大 RN/Flutter。"],
        ],
        [2.4, 6.4, 8.4],
    )
    add_code_block(
        doc,
        [
            "# 本地建议检查命令",
            "npm run lint",
            "npm run build",
            "curl http://localhost:3002/api/health",
            "",
            "# 云端建议检查命令",
            "curl http://127.0.0.1:3002/api/health",
            "curl http://<server-ip>/ops-api/health",
            "curl http://<server-ip>/ops-console/",
        ],
    )


def add_interview_packaging(doc: Document) -> None:
    add_heading(doc, "11. 简历与面试表达", 1)
    add_body(doc, "简历表达要真实、可被追问、能落到页面和代码。不要说“负责全套商业化运营平台”，而要说清楚你做了哪些工程决策和交付。")
    add_table(
        doc,
        ["场景", "推荐说法"],
        [
            [
                "项目简介",
                "开发通用内容运营管理后台，支持内容审核、举报处理、用户状态管理、系统健康检查和审计记录，用于提升内容平台的运营处理效率。",
            ],
            [
                "技术栈",
                "前端使用 React + TypeScript + Vite，使用原生 CSS/CSS Variables 搭建设计体系；后端使用 Node.js/Express 作为 BFF，统一代理真实服务并隔离密钥。",
            ],
            [
                "工程亮点",
                "设计 Mock/Real 双模式，HR 演示默认走脱敏样例数据，真实联调通过 BFF 访问云服务器后端健康检查，兼顾展示稳定性与真实工程闭环。",
            ],
            [
                "安全意识",
                "前端不保存任何后端密钥，用户信息和媒体资源全部脱敏，危险操作采用模拟或二次确认，避免演示环境误操作真实数据。",
            ],
            [
                "部署能力",
                "完成云服务器部署，使用 Nginx 暴露后台访问路径和 API 反向代理，支持公网 URL 直接访问和手机验收。",
            ],
        ],
        [3.0, 14.0],
    )
    add_note_box(
        doc,
        "关于 RN / Flutter 的口径",
        "本项目第一版用 Web 管理后台最快落地，已经覆盖 JS/TS/HTML/CSS/Node.js。RN/Flutter 可以作为移动端方案理解和后续扩展方向，不建议为了简历硬塞一个不稳定模块。",
        "EAF2FF",
    )


def add_risk_controls(doc: Document) -> None:
    add_heading(doc, "12. 风险控制与优先级", 1)
    add_table(
        doc,
        ["风险", "表现", "处理策略"],
        [
            ["时间不足", "页面做不完或细节拖慢", "先完成 Dashboard、Content、Reports、Health；Users 和 Audit 可降级。"],
            ["依赖失败", "安装 UI 库、图表库慢或冲突", "优先原生 CSS 和简单 SVG/数字卡片，不依赖重型库。"],
            ["真实接口不齐", "后端没有 admin API", "BFF 先提供 Mock，Real 模式只接 /health，后续逐步扩展。"],
            ["泄露创意", "页面出现留迹、照片地图、真实业务名", "统一替换为 ContentOps、UGC、内容、媒体资产、风险工单。"],
            ["误操作数据", "真实封禁/删除影响线上数据", "第一版所有危险动作只模拟，不连真实写接口。"],
            ["部署失败", "公网打不开或路由刷新 404", "Nginx 使用独立路径和 SPA fallback，保留本地可演示版本。"],
        ],
        [3.2, 5.0, 8.8],
    )
    add_heading(doc, "13. 当前最推荐的执行顺序", 1)
    add_bullets(
        doc,
        [
            "第一轮：只做 Web + Mock，全页面能跑起来，30 秒看懂项目价值。",
            "第二轮：加入 Node BFF，把 /health 从真实服务器接进健康页。",
            "第三轮：部署到云服务器，拿到 /ops-console/ 公网 URL。",
            "第四轮：补 README、截图、简历 bullet 和面试讲稿。",
            "第五轮：如果还有时间，再补审计日志、筛选、简单图表和权限细节。",
        ],
        numbered=True,
    )
    add_note_box(
        doc,
        "最终判断标准",
        "如果今晚只能完成一件事，就完成“可访问 URL + 五个可信页面 + 一个真实健康检查”。这比半成品复杂系统更能打动 HR 和面试官。",
        "EAF7EF",
    )


def add_hr_cover(doc: Document) -> None:
    for _ in range(3):
        doc.add_paragraph()
    title = doc.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = title.add_run("ContentOps Console\n通用内容运营管理后台")
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(24)
    run.font.bold = True
    run.font.color.rgb = COLORS["blue_dark"]

    subtitle = doc.add_paragraph()
    subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = subtitle.add_run("项目展示版 / 面试沟通材料")
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(13)
    run.font.color.rgb = COLORS["muted"]

    doc.add_paragraph()
    table = doc.add_table(rows=4, cols=2)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    rows = [
        ("项目类型", "Web 后台管理系统 / 内容运营平台"),
        ("核心技术", "React、TS、HTML/CSS、Node.js、Express"),
        ("项目亮点", "Mock/Real 双模式、BFF 安全隔离、云端部署、运营闭环"),
        ("展示状态", "可部署为公网 URL，支持 HR 与面试官直接访问"),
    ]
    for row_idx, (key, value) in enumerate(rows):
        set_cell_border(table.cell(row_idx, 0))
        set_cell_border(table.cell(row_idx, 1))
        set_cell_shading(table.cell(row_idx, 0), "EAF2FF")
        set_cell_text(table.cell(row_idx, 0), key, True, COLORS["blue_dark"], 10)
        set_cell_text(table.cell(row_idx, 1), value, False, COLORS["ink"], 10)

    doc.add_page_break()


def add_hr_overview(doc: Document) -> None:
    add_heading(doc, "1. 项目概述", 1)
    add_body(
        doc,
        "ContentOps Console 是一个面向内容平台的运营管理后台，覆盖内容审核、举报处理、用户状态管理、"
        "系统健康监控和操作日志等典型后台场景。项目重点展示前端工程化、TypeScript 类型建模、"
        "Node.js BFF 接口聚合、云服务器部署和安全脱敏意识。",
    )
    add_table(
        doc,
        ["模块", "能力说明", "展示价值"],
        [
            ["仪表盘", "展示内容量、待处理工单、系统状态等核心指标。", "让面试官快速理解业务场景和后台价值。"],
            ["内容管理", "支持内容列表、状态筛选、审核动作和媒体预览。", "体现后台常见 CRUD 与审核流程设计能力。"],
            ["举报处理", "管理举报工单、优先级、处理状态和处理记录。", "体现风险治理和运营闭环意识。"],
            ["用户管理", "展示用户状态、风险标签和脱敏用户信息。", "体现数据安全与后台信息架构能力。"],
            ["系统健康", "通过 BFF 代理真实后端健康检查。", "体现真实联调、部署和运维可观测能力。"],
        ],
        [3.0, 7.0, 7.0],
    )
    add_note_box(
        doc,
        "项目定位",
        "这是一个可演示、可部署、可写进简历的通用内容运营后台，重点不是堆砌页面，而是完整体现从前端到 BFF 到云端部署的工程闭环。",
        "EAF7EF",
    )


def add_hr_stack(doc: Document) -> None:
    add_heading(doc, "2. 技术栈与选型", 1)
    add_table(
        doc,
        ["技术", "项目中的使用方式", "选择原因"],
        [
            ["React", "构建后台页面、组件、路由和状态交互。", "适合快速搭建复杂 Web 管理界面。"],
            ["TypeScript", "定义内容、举报、用户、健康状态等业务模型。", "提升可维护性，减少接口字段错误。"],
            ["HTML/CSS", "使用语义结构、响应式布局、CSS Variables 搭建设计体系。", "展示基础前端能力，不完全依赖组件库。"],
            ["Node.js", "作为 BFF 层承接前端请求。", "统一鉴权、接口聚合、隔离后端密钥。"],
            ["Express", "实现 /api/* 管理后台接口。", "轻量、稳定、开发速度快。"],
            ["Nginx", "部署静态资源并反向代理 BFF。", "便于云服务器公网访问。"],
            ["Docker/PM2", "用于服务启动和运维托管。", "提升部署可复现性和稳定性。"],
        ],
        [3.0, 7.2, 6.8],
    )
    add_body(
        doc,
        "关于 RN / Flutter：本项目当前定位是 Web 管理后台，优先选择 React Web 是为了最快完成可访问后台和云端部署。"
        "移动端跨端方案可作为后续扩展方向，但第一版不为凑技术栈而引入不稳定模块。",
    )


def add_hr_architecture(doc: Document) -> None:
    add_heading(doc, "3. 系统架构", 1)
    add_code_block(
        doc,
        [
            "User Browser",
            "  -> React + TypeScript Admin Web",
            "      -> API Adapter (Mock / Real)",
            "          -> Node.js Express BFF",
            "              -> Existing Backend Health/API",
            "              -> Database / Object Storage behind backend boundary",
        ],
    )
    add_table(
        doc,
        ["设计点", "说明"],
        [
            ["Mock/Real 双模式", "演示环境默认使用脱敏样例数据，真实联调通过 BFF 接入后端健康检查。"],
            ["BFF 安全隔离", "前端不保存后端密钥，真实服务地址和敏感配置只存在服务端环境变量。"],
            ["可部署架构", "前端构建为静态资源，Nginx 负责访问路径和 API 反向代理。"],
            ["可观测能力", "健康页展示后端、数据库、对象存储等服务状态，便于验收部署结果。"],
        ],
        [4.0, 13.0],
    )


def add_hr_highlights(doc: Document) -> None:
    add_heading(doc, "4. 项目亮点", 1)
    add_bullets(
        doc,
        [
            "使用 TypeScript 对内容、举报、用户和健康状态进行类型建模，降低前后端字段不一致风险。",
            "设计 Mock/Real 双模式，既保证演示稳定性，又保留真实后端联调能力。",
            "使用 Node.js/Express BFF 隔离前端与后端，避免密钥、Token、数据库连接等敏感信息暴露在浏览器侧。",
            "页面以真实后台场景组织，覆盖仪表盘、内容审核、举报工单、用户管理和系统健康检查。",
            "支持云服务器部署，前端静态资源和 BFF API 可通过 Nginx 对外提供公网访问。",
            "展示数据统一脱敏，避免真实手机号、用户隐私和生产环境敏感信息泄露。",
        ],
    )


def add_hr_resume(doc: Document) -> None:
    add_heading(doc, "5. 简历可用描述", 1)
    add_table(
        doc,
        ["位置", "推荐文案"],
        [
            [
                "项目名称",
                "ContentOps Console - 通用内容运营管理后台",
            ],
            [
                "项目描述",
                "基于 React + TypeScript + Node.js 开发内容运营管理后台，支持内容审核、举报处理、用户状态管理、系统健康监控等模块，并完成云服务器部署。",
            ],
            [
                "职责描述",
                "负责前端页面架构、TypeScript 业务模型、Mock/Real 数据模式、Node.js BFF 接口设计、部署联调和演示环境脱敏处理。",
            ],
            [
                "技术亮点",
                "通过 BFF 代理真实后端健康检查，隔离敏感配置；使用 Mock 数据保证 HR 演示稳定，使用 Real 模式验证云端服务可用性。",
            ],
            [
                "成果描述",
                "交付可公网访问的后台演示地址，形成从需求拆解、前端实现、接口联调到云端部署的完整工程闭环。",
            ],
        ],
        [3.2, 13.8],
    )


def add_hr_interview_qa(doc: Document) -> None:
    add_heading(doc, "6. 面试可讲问题", 1)
    add_table(
        doc,
        ["问题", "回答要点"],
        [
            [
                "为什么用 React + TS？",
                "后台页面状态和表格交互较多，React 适合快速组件化，TypeScript 能约束接口字段并提升维护性。",
            ],
            [
                "为什么加 Node.js BFF？",
                "BFF 可以聚合接口、统一鉴权、隐藏后端密钥，并让前端只依赖稳定的 /api/* 接口。",
            ],
            [
                "Mock 数据是不是假的？",
                "Mock 用于演示稳定和脱敏；真实联调通过健康检查等安全读接口验证，后续可逐步替换为真实管理接口。",
            ],
            [
                "如何保证安全？",
                "前端不保存任何密钥；展示数据脱敏；危险操作先做模拟或二次确认；真实写操作不在演示环境开放。",
            ],
            [
                "项目最有价值的地方？",
                "不是单个页面，而是完成了需求拆解、前端工程化、BFF、真实联调、云端部署和可演示交付的闭环。",
            ],
        ],
        [5.0, 12.0],
    )


def build_hr_document() -> None:
    doc = Document()
    configure_document(doc, "ContentOps Console 项目展示版 | 面试沟通材料")
    add_hr_cover(doc)
    add_hr_overview(doc)
    add_hr_stack(doc)
    add_hr_architecture(doc)
    add_hr_highlights(doc)
    add_hr_resume(doc)
    doc.add_page_break()
    add_hr_interview_qa(doc)
    HR_OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    doc.save(HR_OUTPUT)
    print(HR_OUTPUT)


def build_document() -> None:
    doc = Document()
    configure_document(doc, "ContentOps Console 开发行动指南 | 内部执行版")
    add_cover(doc)
    add_executive_summary(doc)
    add_scope(doc)
    add_architecture(doc)
    add_implementation_steps(doc)
    add_page_specs(doc)
    add_api_contract(doc)
    add_deployment(doc)
    add_acceptance(doc)
    add_interview_packaging(doc)
    add_risk_controls(doc)

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    doc.save(OUTPUT)
    print(OUTPUT)


if __name__ == "__main__":
    build_document()
    build_hr_document()
