from pathlib import Path

from docx import Document
from docx.enum.table import WD_ALIGN_VERTICAL, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Inches, Pt, RGBColor


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs" / "留迹App项目经历_现状与规划_面试版_20260520.docx"

ACCENT = "123A73"
ACCENT_2 = "1D6F5F"
BLUE_LIGHT = "EAF2FF"
GREEN_LIGHT = "EAF7F0"
YELLOW_LIGHT = "FFF7E6"
GRAY_LIGHT = "F5F7FA"
TEXT = "1F2937"
MUTED = "64748B"
BORDER = "B7C9E8"


def set_east_asia_font(run, size=10.5, bold=False, color=TEXT):
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(size)
    run.font.bold = bold
    if color:
        run.font.color.rgb = RGBColor.from_string(color)


def paragraph(doc, text="", size=10.5, bold=False, color=TEXT, align=None, before=0, after=4, line=1.16):
    p = doc.add_paragraph()
    if align is not None:
        p.alignment = align
    p.paragraph_format.space_before = Pt(before)
    p.paragraph_format.space_after = Pt(after)
    p.paragraph_format.line_spacing = line
    if text:
        r = p.add_run(text)
        set_east_asia_font(r, size=size, bold=bold, color=color)
    return p


def heading(doc, text, level=1):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(14 if level == 1 else 8)
    p.paragraph_format.space_after = Pt(6)
    r = p.add_run(text)
    set_east_asia_font(r, size=17 if level == 1 else 13, bold=True, color=ACCENT)
    return p


def bullet(doc, text, level=0):
    p = doc.add_paragraph(style="List Bullet")
    p.paragraph_format.left_indent = Cm(0.55 + level * 0.45)
    p.paragraph_format.space_after = Pt(3)
    p.paragraph_format.line_spacing = 1.12
    r = p.add_run(text)
    set_east_asia_font(r, size=10.0, color=TEXT)
    return p


def number(doc, text):
    p = doc.add_paragraph(style="List Number")
    p.paragraph_format.space_after = Pt(3)
    p.paragraph_format.line_spacing = 1.12
    r = p.add_run(text)
    set_east_asia_font(r, size=10.0, color=TEXT)
    return p


def shade(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def borders(table, color=BORDER):
    tbl_pr = table._tbl.tblPr
    tbl_borders = tbl_pr.first_child_found_in("w:tblBorders")
    if tbl_borders is None:
        tbl_borders = OxmlElement("w:tblBorders")
        tbl_pr.append(tbl_borders)
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        tag = f"w:{edge}"
        element = tbl_borders.find(qn(tag))
        if element is None:
            element = OxmlElement(tag)
            tbl_borders.append(element)
        element.set(qn("w:val"), "single")
        element.set(qn("w:sz"), "6")
        element.set(qn("w:space"), "0")
        element.set(qn("w:color"), color)


def margins(cell, top=110, start=120, bottom=110, end=120):
    tc_pr = cell._tc.get_or_add_tcPr()
    tc_mar = tc_pr.first_child_found_in("w:tcMar")
    if tc_mar is None:
        tc_mar = OxmlElement("w:tcMar")
        tc_pr.append(tc_mar)
    for name, value in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = tc_mar.find(qn(f"w:{name}"))
        if node is None:
            node = OxmlElement(f"w:{name}")
            tc_mar.append(node)
        node.set(qn("w:w"), str(value))
        node.set(qn("w:type"), "dxa")


def cell_text(cell, text, size=9.2, bold=False, color=TEXT, align=WD_ALIGN_PARAGRAPH.LEFT):
    cell.text = ""
    p = cell.paragraphs[0]
    p.alignment = align
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.12
    r = p.add_run(str(text))
    set_east_asia_font(r, size=size, bold=bold, color=color)
    cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
    margins(cell)


def set_col_widths(table, widths_cm):
    for row in table.rows:
        for index, width in enumerate(widths_cm):
            row.cells[index].width = Cm(width)


def add_table(doc, headers, rows, widths_cm=None, fill=BLUE_LIGHT, size=8.8):
    table = doc.add_table(rows=1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.style = "Table Grid"
    for index, header in enumerate(headers):
        cell = table.rows[0].cells[index]
        shade(cell, fill)
        cell_text(cell, header, bold=True, color=ACCENT, size=size, align=WD_ALIGN_PARAGRAPH.CENTER)
    for row in rows:
        cells = table.add_row().cells
        for index, value in enumerate(row):
            align = WD_ALIGN_PARAGRAPH.CENTER if index == 0 or str(value) in {
                "已完成",
                "进行中",
                "规划中",
                "未完成",
                "P0",
                "P1",
                "P2",
            } else WD_ALIGN_PARAGRAPH.LEFT
            cell_text(cells[index], value, size=size, align=align)
    borders(table)
    if widths_cm:
        set_col_widths(table, widths_cm)
    paragraph(doc, "", size=2, after=4)
    return table


def callout(doc, title, body, fill=YELLOW_LIGHT):
    table = doc.add_table(rows=1, cols=1)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    cell = table.rows[0].cells[0]
    shade(cell, fill)
    margins(cell, 180, 220, 180, 220)
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(3)
    r = p.add_run(title)
    set_east_asia_font(r, size=11.0, bold=True, color=ACCENT)
    p2 = cell.add_paragraph()
    p2.paragraph_format.line_spacing = 1.15
    p2.paragraph_format.space_after = Pt(0)
    r2 = p2.add_run(body)
    set_east_asia_font(r2, size=9.6, color=TEXT)
    borders(table, color="E5C76B")
    paragraph(doc, "", size=2, after=3)


def set_document_defaults(doc):
    section = doc.sections[0]
    section.top_margin = Inches(0.68)
    section.bottom_margin = Inches(0.68)
    section.left_margin = Inches(0.72)
    section.right_margin = Inches(0.72)

    styles = doc.styles
    styles["Normal"].font.name = "Microsoft YaHei"
    styles["Normal"]._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    styles["Normal"].font.size = Pt(10.5)
    styles["Normal"].font.color.rgb = RGBColor.from_string(TEXT)


def add_cover(doc):
    paragraph(doc, "留迹 / MapPhotoApp", size=13, bold=True, color=ACCENT, align=WD_ALIGN_PARAGRAPH.CENTER, after=2)
    paragraph(doc, "项目经历、当前现状与未来规划", size=24, bold=True, color=ACCENT, align=WD_ALIGN_PARAGRAPH.CENTER, after=6)
    paragraph(
        doc,
        "面试版｜可拆分为简历项目描述、技术亮点、项目复盘和后续规划",
        size=11.5,
        color=MUTED,
        align=WD_ALIGN_PARAGRAPH.CENTER,
        after=16,
    )
    callout(
        doc,
        "一句话介绍",
        "留迹是一款 Android 生活地图相册 App：把手机照片、拍摄时间和地理位置组织成可回看的生活地图，并在此基础上扩展公开动态、社群互动、云端同步和后续运营能力。",
        fill=BLUE_LIGHT,
    )
    add_table(
        doc,
        ["维度", "当前结论"],
        [
            ["项目阶段", "MVP 已完成账号、地图相册、社群、云端部署和阶段 6.6 运维加固；已用 Git 标签 liuji-6.6 存档。"],
            ["技术路线", "Android Kotlin + Jetpack Compose + Room + CameraX + 高德地图 SDK；后端 Kotlin Ktor + PostgreSQL + MinIO + Docker Compose。"],
            ["面试定位", "不是一个简单 Demo，而是一个从移动端、后端、数据、对象存储、部署、日志、备份、CI 到后续产品化规划的完整工程项目。"],
            ["表达边界", "当前仍属于 MVP/试用阶段；真实短信、域名 HTTPS、公测、商业化和完整管理后台仍在后续规划中，不建议在面试中夸大为已商用上线。"],
        ],
        widths_cm=[3.0, 14.0],
        fill=GREEN_LIGHT,
        size=9.0,
    )
    paragraph(doc, "整理日期：2026-05-20", size=9.5, color=MUTED, align=WD_ALIGN_PARAGRAPH.RIGHT)
    doc.add_page_break()


def add_summary_page(doc):
    heading(doc, "1. 面试可用摘要", 1)
    paragraph(
        doc,
        "这部分可以直接用于项目经历开场。建议在面试中先讲业务价值，再讲技术架构，最后讲工程化与未来规划。",
    )
    add_table(
        doc,
        ["面试问题", "推荐回答"],
        [
            [
                "项目是什么",
                "留迹是一个 Android 生活地图相册项目，核心是把用户手机中的照片、时间和位置组织成地图化回忆，并支持社区动态、账号体系和云端服务。",
            ],
            [
                "做到了什么程度",
                "当前完成了账号登录、Token 会话、本地照片导入、账号级数据隔离、地图打点、拍照保存、社群发帖评论点赞举报、图片上传、云端 Docker 部署、健康检查、日志审计、备份和 CI。",
            ],
            [
                "技术亮点",
                "移动端用 Compose + MVVM + Room 管理 UI 与本地数据；后端用 Ktor + PostgreSQL + Flyway 管理接口和迁移；图片走 MinIO 对象存储；部署用 Docker Compose，并补了 requestId、审计日志、迁移守卫和备份脚本。",
            ],
            [
                "你解决了什么问题",
                "解决了照片归属、账号切换数据隔离、照片定位补点、重复导入、云端图片链路、内容举报审核、服务可观测和上线前恢复能力等问题。",
            ],
            [
                "未来怎么做",
                "下一阶段先做产品体验和 UI 重构，让用户 30 秒内理解产品价值；随后补管理后台、HTTPS/隐私合规、灰度公测、市场验证和商业化能力。",
            ],
        ],
        widths_cm=[3.1, 13.8],
        fill=BLUE_LIGHT,
        size=8.8,
    )
    callout(
        doc,
        "简历一句话版本",
        "主导/参与开发“留迹”Android 生活地图相册项目，完成从移动端照片地图、账号体系、社群互动到 Kotlin Ktor 后端、PostgreSQL/MinIO 存储、Docker 云端部署、日志审计、备份与 CI 的 MVP 工程闭环。",
        fill=YELLOW_LIGHT,
    )


def add_current_status(doc):
    heading(doc, "2. 当前 App 现状", 1)
    paragraph(
        doc,
        "当前版本以阶段 6.6 为稳定存档点，核心目标已经从“功能能跑”推进到“具备最小可运维闭环”。实时服务器是否在线需要以最新 /health 检查为准，本文件按仓库和阶段验收记录整理。",
    )
    add_table(
        doc,
        ["模块", "已完成能力", "面试表达重点"],
        [
            [
                "账号与会话",
                "手机号验证码登录、Access/Refresh Token、刷新、退出、会话列表/撤销、账号注销、个人资料更新。",
                "不是只做登录页，而是围绕会话生命周期、设备信息和退出/注销路径做了完整闭环。",
            ],
            [
                "本地照片与地图",
                "CameraX 拍照、系统相册 MediaStore 导入、EXIF 定位读取、近时刻定位兜底、Room 本地存储、地图点位聚合与照片详情。",
                "把移动端权限、照片元数据、定位和本地数据库结合起来，形成生活地图核心体验。",
            ],
            [
                "账号级数据隔离",
                "照片表包含 ownerUserId；A/B 账号照片隔离；未归属旧照片需用户确认；退出或切换账号清空运行态。",
                "体现隐私意识和多账号边界，避免一个设备上不同账号互相看到照片。",
            ],
            [
                "社群/动态基础",
                "帖子、图片、评论、点赞/取消点赞、举报、分页/游标兼容、作者基础信息、内容审核状态。",
                "社区不是纯前端假页面，已具备后端接口、对象存储和内容治理基础。",
            ],
            [
                "云端部署",
                "腾讯云单机 Docker Compose 部署；Nginx 暴露 80；backend、PostgreSQL、MinIO 运行于容器网络；Android 可通过公网 IP 访问。",
                "完成从本地开发到真机无线访问服务器的联调，不再依赖 USB 端口转发。",
            ],
            [
                "运维与工程纪律",
                "requestId 链路日志、健康检查覆盖 DB 与 MinIO、审计日志、备份/恢复脚本、Flyway 迁移守卫、GitHub Actions 最小 CI。",
                "亮点在工程化：能定位问题、能备份恢复、能避免高风险迁移直接上线。",
            ],
        ],
        widths_cm=[2.7, 7.0, 7.2],
        fill=GREEN_LIGHT,
        size=8.4,
    )

    heading(doc, "2.1 当前仍需诚实说明的边界", 2)
    for item in [
        "真实短信服务、微信/QQ 正式登录、域名 HTTPS、应用商店上架还未进入完成态；当前账号链路主要用于 MVP 和联调验证。",
        "消息私聊、完整好友关系、真实朋友圈权限、后台管理前端、商业化能力仍属于后续阶段。",
        "阶段 7 的重点不是继续堆功能，而是先做产品定位、UI 重构和同步/离线体验，让真实用户能理解并愿意持续使用。",
    ]:
        bullet(doc, item)


def add_architecture(doc):
    doc.add_page_break()
    heading(doc, "3. 技术架构", 1)
    add_table(
        doc,
        ["层级", "当前技术选型", "为什么这样设计"],
        [
            [
                "Android 客户端",
                "Kotlin、Jetpack Compose、Material 3、MVVM、StateFlow、Room、CameraX、Coil、高德地图 SDK。",
                "Compose 适合快速迭代 UI；Room 承担离线和本地照片索引；CameraX/MediaStore/定位形成照片地图核心闭环。",
            ],
            [
                "本地数据层",
                "PhotoEntity + PhotoDao + PhotoRepository，照片按 ownerUserId 隔离，支持 mediaId、uri、时间、定位、同步状态等字段。",
                "为多账号隔离、重复照片治理、离线查看、后续云同步打基础。",
            ],
            [
                "后端 API",
                "Kotlin Ktor、统一 JSON 响应、StatusPages 错误处理、CORS、OpenAPI/Docs、Auth/Users/Sessions/Uploads/Posts/Admin 路由。",
                "接口分组清晰，移动端只通过 API 访问后端，避免 Android 直连数据库或对象存储密钥。",
            ],
            [
                "数据库与迁移",
                "PostgreSQL 16、Flyway V1-V7 迁移，覆盖账号、社群、Token 加固、设备风控、注销、分页一致性、内容安全。",
                "PostgreSQL 更适合后续空间数据、复杂查询和长期扩展；Flyway 让表结构演进有记录、可验证。",
            ],
            [
                "对象存储",
                "MinIO 存储社区图片，后端上传接口返回可访问 URL，云端通过 Nginx /minio 代理。",
                "把图片从数据库中剥离，后续可平滑迁移到 COS/OSS + CDN。",
            ],
            [
                "部署与运维",
                "Docker Compose：nginx + backend + postgres + minio；环境变量注入密钥；/health 检查数据库和对象存储。",
                "适合早期低成本部署和可重复交付，同时预留云数据库、托管对象存储、负载均衡演进空间。",
            ],
            [
                "质量保障",
                "Git tag 阶段存档、验收文档、PowerShell 运维脚本、GitHub Actions backend-test/android-build/migration-guard。",
                "形成从开发、验收、部署、回滚到证据链的工程纪律。",
            ],
        ],
        widths_cm=[2.8, 6.2, 7.9],
        fill=BLUE_LIGHT,
        size=8.25,
    )
    callout(
        doc,
        "架构讲法",
        "面试时可以按“端、云、数据、工程化”四层讲：Android 负责采集与呈现，Ktor 后端负责账号/社群/上传，PostgreSQL 与 MinIO 分别承载结构化数据和图片对象，Docker/CI/日志/备份保证项目可运行、可追踪、可恢复。",
        fill=YELLOW_LIGHT,
    )


def add_highlights(doc):
    heading(doc, "4. 高价值亮点拆解", 1)
    highlights = [
        (
            "亮点一：照片地图核心链路",
            "通过 CameraX、MediaStore、EXIF、定位服务和 Room，把手机照片转成带时间、地点、来源和账号归属的本地记录；有 GPS 的照片直接打点，没有 GPS 但拍摄时间接近当前位置的照片使用近期定位补点。",
            "可以体现移动端系统能力整合、权限处理、离线数据建模和用户核心价值闭环。",
        ),
        (
            "亮点二：账号级数据隔离",
            "照片数据不再只是设备级，而是按 ownerUserId 归属；切换账号会清理 UI 运行态，旧照片需要用户确认归属，账号注销时可删除本地数据。",
            "这是隐私与安全思维的体现，比简单 Demo 更接近真实用户场景。",
        ),
        (
            "亮点三：社群内容闭环",
            "后端支持发帖、图片上传、评论、点赞、取消点赞、举报、审核、删除和分页；图片走 MinIO，对象清理和内容安全状态在阶段 6.5 后补强。",
            "可以说明自己不仅做展示页，也处理了内容生产、互动和治理链路。",
        ),
        (
            "亮点四：Token 与会话安全",
            "账号体系围绕 Access Token、Refresh Token、会话撤销、设备 ID、限流、错误码和注销流程做了多阶段加固。",
            "适合回答“登录安全怎么设计”“用户注销怎么处理”“多设备会话怎么管理”等问题。",
        ),
        (
            "亮点五：云端部署与手机联调",
            "从本地 Docker 发展到腾讯云 Docker Compose，Nginx 对外暴露 80，PostgreSQL/MinIO 不直接暴露，Android 构建时通过 BACKEND_BASE_URL 指向服务器。",
            "体现真实部署能力：手机无需 USB 或 adb reverse，也能访问云端后台。",
        ),
        (
            "亮点六：最小可运维闭环",
            "阶段 6.6 加入 requestId、审计日志、/health 检查 DB 与 MinIO、备份恢复脚本、迁移守卫和 CI。",
            "这是项目经历里很能加分的部分：你不只是会写功能，还考虑了上线前的可观测、可恢复和变更纪律。",
        ),
    ]
    for title, body, value in highlights:
        callout(doc, title, f"{body}\n\n面试价值：{value}", fill=GRAY_LIGHT)

    heading(doc, "4.1 可以写进简历的技术关键词", 2)
    add_table(
        doc,
        ["方向", "关键词"],
        [
            ["Android", "Kotlin、Jetpack Compose、MVVM、StateFlow、Room、CameraX、MediaStore、EXIF、定位、Coil、高德地图 SDK"],
            ["后端", "Kotlin Ktor、REST API、统一响应、JWT、Refresh Token、限流、OpenAPI、错误码、审计日志"],
            ["数据与存储", "PostgreSQL、Flyway、MinIO、对象存储、图片上传、分页/游标、数据隔离"],
            ["部署与工程化", "Docker Compose、Nginx、腾讯云 CVM、环境变量、健康检查、备份恢复、GitHub Actions、迁移守卫"],
            ["产品与规划", "MVP、阶段化验收、UI 重构、Figma 原型、灰度发布、种子用户验证、商业化探索"],
        ],
        widths_cm=[3.0, 13.8],
        fill=GREEN_LIGHT,
        size=8.7,
    )


def add_resume_and_interview(doc):
    doc.add_page_break()
    heading(doc, "5. 简历与面试话术", 1)
    callout(
        doc,
        "简历项目描述（偏完整）",
        "留迹 / MapPhotoApp：一款 Android 生活地图相册应用，支持用户登录、系统照片导入、照片定位打点、地图聚合浏览、拍照记录、社群动态、图片上传与举报审核。项目采用 Kotlin + Jetpack Compose + Room + CameraX + 高德地图 SDK 开发移动端，后端采用 Kotlin Ktor + PostgreSQL + MinIO，并通过 Docker Compose 部署到腾讯云。项目按阶段建立验收文档、Flyway 数据库迁移、requestId 链路日志、审计日志、备份恢复脚本和 GitHub Actions CI，形成从功能 MVP 到云端联调和上线前加固的工程闭环。",
        fill=BLUE_LIGHT,
    )
    paragraph(doc, "简历 Bullet 版本：", bold=True, color=ACCENT)
    for item in [
        "负责/参与 Android 端核心架构，使用 Jetpack Compose + MVVM + Room 实现账号态、照片列表、地图相册、拍照保存和本地照片导入。",
        "设计照片归属与隐私隔离模型，通过 ownerUserId、导入确认和账号切换清理，解决多账号共享设备下的数据串号问题。",
        "实现照片定位链路，结合 EXIF GPS、MediaStore 元数据和近期定位兜底，将本地照片转换为可在地图上聚合展示的生活轨迹。",
        "建设 Ktor 后端账号、社群、上传和管理接口，使用 PostgreSQL + Flyway 管理结构化数据，MinIO 承载图片对象。",
        "完成腾讯云 Docker Compose 部署和 Android 真机无线联调，引入 requestId、审计日志、健康检查、备份恢复脚本、迁移守卫和 CI。",
    ]:
        bullet(doc, item)

    heading(doc, "5.1 STAR 案例", 2)
    add_table(
        doc,
        ["主题", "STAR 表达"],
        [
            [
                "账号级照片隔离",
                "S：早期照片按设备存储，多账号切换会互相看到照片。T：需要让照片从设备级升级到账号级。A：给照片表增加 ownerUserId，登录后只观察当前用户照片，旧照片通过导入弹窗确认归属，退出/切换账号清空运行态。R：A/B 账号数据隔离，隐私风险降低，也为后续云同步打基础。",
            ],
            [
                "云端联调",
                "S：本地联调依赖电脑和 USB，手机无法真实访问服务器。T：把后端部署到公网，让 Android 包可直接访问。A：用 Docker Compose 部署 backend、PostgreSQL、MinIO 和 Nginx，只开放 80 端口；Android 通过 Gradle 参数注入 BACKEND_BASE_URL。R：手机浏览器和 App 都能通过公网 IP 访问 /health 和业务接口。",
            ],
            [
                "运维加固",
                "S：MVP 功能能跑，但问题定位、恢复和迁移风险不可控。T：补齐最低限度上线前工程纪律。A：加入 X-Request-Id、审计日志、健康检查、备份恢复脚本、Flyway 迁移守卫和 CI。R：问题可串联日志定位，数据库可备份恢复，高风险迁移进入发布前检查。",
            ],
        ],
        widths_cm=[3.0, 13.9],
        fill=YELLOW_LIGHT,
        size=8.25,
    )

    heading(doc, "5.2 面试中要避免的夸大说法", 2)
    for item in [
        "不要说“已经商用上线”，更准确是“完成 MVP、云端联调和阶段 6.6 稳定性存档”。",
        "不要说“真实微信/QQ/短信都已接入”，更准确是“账号体系和接口已预留，真实第三方服务属于公测前任务”。",
        "不要说“有完整朋友圈和私聊”，更准确是“社群动态、评论、点赞、举报已完成；好友关系和消息私聊仍在规划”。",
    ]:
        bullet(doc, item)


def add_roadmap(doc):
    doc.add_page_break()
    heading(doc, "6. 未来规划", 1)
    paragraph(
        doc,
        "后续路线不是盲目堆功能，而是从产品理解、运营后台、安全合规、市场验证再到商业化逐步推进。",
    )
    add_table(
        doc,
        ["阶段", "主题", "重点任务", "完成标准"],
        [
            [
                "7",
                "产品体验与 UI 重构",
                "先写设计文档，再做 Figma 静态稿，最后转 Android；重构首页、动态、地图相册、消息、我的；移除假数据和死入口。",
                "用户 30 秒内理解“把照片变成可回看的生活地图”；五栏静态体验可走通。",
            ],
            [
                "8",
                "管理后台 MVP",
                "管理员登录、用户管理、内容管理、举报处理、基础数据看板。",
                "管理员可处理封禁、删帖、举报；后台接口普通用户不可调用。",
            ],
            [
                "9",
                "安全合规与运营基础",
                "域名 + HTTPS、隐私政策、用户协议、第三方服务接入前置检查、日志告警、备份演练。",
                "公网只开放必要端口；App 使用 HTTPS；隐私授权路径清晰。",
            ],
            [
                "10",
                "小范围市场验证",
                "招募 20-50 名种子用户，验证生活地图、照片回忆、动态互动是否有持续价值。",
                "至少 20 人完成核心流程，收集有效反馈，观察 7 日内回访/复用。",
            ],
            [
                "11",
                "公测准备",
                "真实短信/微信/QQ 登录、反馈渠道、灰度策略、版本回滚、内容安全 API。",
                "具备小规模外部用户承载能力，风险处理闭环可执行。",
            ],
            [
                "12",
                "商业化与增长",
                "探索云备份容量、足迹报告、高级回忆卡、隐私空间、低成本传播。",
                "形成真实用户案例、免费/付费边界和可验证付费假设。",
            ],
        ],
        widths_cm=[1.1, 3.0, 7.0, 5.8],
        fill=BLUE_LIGHT,
        size=8.1,
    )
    heading(doc, "6.1 阶段 7 第一轮落地口径", 2)
    for item in [
        "主定位：生活地图；动态和同步工具感作为辅助，不抢主线。",
        "底部导航：首页、动态、地图相册、消息、我的。",
        "动态：公开朋友圈感，先复用现有社区能力，不立即做完整好友关系。",
        "消息：阶段 7 明确建设中，不放假聊天列表。",
        "交付顺序：设计文档 -> Figma 静态稿 -> Android 静态可走通 -> 再逐步接真实数据。",
    ]:
        number(doc, item)


def add_evidence_and_next_steps(doc):
    doc.add_page_break()
    heading(doc, "7. 证据链与可展示材料", 1)
    add_table(
        doc,
        ["材料", "用途"],
        [
            ["Git 标签 liuji-6.6", "证明阶段 6.6 云端部署和运维加固已作为稳定版本存档。"],
            ["docs/STAGE_1-6_6_ACCEPTANCE.md", "证明项目不是口头描述，而是按阶段验收推进。"],
            ["docker-compose.cloud.yml", "展示云端部署拓扑：nginx、backend、postgres、minio。"],
            [".github/workflows/ci-stage6.yml", "展示 CI 覆盖后端测试、Android 构建和迁移守卫。"],
            ["tools/ops/backup_postgres.ps1 / restore_postgres.ps1", "展示备份恢复意识，适合面试中讲可恢复性。"],
            ["Android 真机截图 / /health 返回截图", "展示实际运行效果和云端联通证据。"],
            ["后续 Figma 静态稿", "用于阶段 7 UI 重构和产品表达展示。"],
        ],
        widths_cm=[5.5, 11.2],
        fill=GREEN_LIGHT,
        size=8.5,
    )
    callout(
        doc,
        "下一步建议",
        "如果这份文档用于正式投递，建议再补 3 类材料：1）App 首页/地图/社群截图；2）云端 /health 和 Docker 容器状态截图；3）一页 Figma 新 UI 静态稿。这样简历、面试讲述和作品集证据链会闭合。",
        fill=YELLOW_LIGHT,
    )


def add_appendix(doc):
    doc.add_page_break()
    heading(doc, "附录：面试快问快答", 1)
    qa = [
        (
            "为什么使用 PostgreSQL？",
            "当前项目有账号、社群、评论、举报、会话、照片元数据等关系型数据，后续还可能涉及空间查询、统计分析和复杂筛选。PostgreSQL 在一致性、迁移、复杂查询和长期扩展上更适合这个方向。",
        ),
        (
            "为什么不用数据库存图片？",
            "图片是大对象，放数据库会增加备份、查询和传输压力。项目使用 MinIO 做对象存储，数据库只存图片 URL、objectName、状态和业务关系，后续可迁移到云对象存储和 CDN。",
        ),
        (
            "你怎么处理隐私问题？",
            "目前已经做了账号级数据隔离、退出/注销路径、日志脱敏和敏感字段不进入客户端；后续会补隐私政策、用户协议、相册同步范围设置、Wi-Fi only、隐藏相册排除和 HTTPS。",
        ),
        (
            "如果线上出问题怎么查？",
            "请求通过 X-Request-Id 串联日志，/health 可检查 DB 和对象存储，关键动作有审计日志；数据库有备份恢复脚本，迁移前有守卫脚本防止高风险 DDL 直接上线。",
        ),
        (
            "项目最大的不足是什么？",
            "当前不足主要在产品体验和真实运营能力：UI 还需要重构，真实短信/第三方登录、HTTPS、管理后台、公测合规和监控告警还在规划中。阶段 7 会先解决用户理解和核心体验问题。",
        ),
    ]
    for q, a in qa:
        callout(doc, q, a, fill=GRAY_LIGHT)


def add_footer(section):
    footer = section.footer
    p = footer.paragraphs[0]
    p.text = ""
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("留迹 / MapPhotoApp 项目经历整理｜面试版")
    set_east_asia_font(r, size=8.5, color=MUTED)


def build_doc():
    doc = Document()
    set_document_defaults(doc)
    add_footer(doc.sections[0])

    add_cover(doc)
    add_summary_page(doc)
    add_current_status(doc)
    add_architecture(doc)
    add_highlights(doc)
    add_resume_and_interview(doc)
    add_roadmap(doc)
    add_evidence_and_next_steps(doc)
    add_appendix(doc)

    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    build_doc()
