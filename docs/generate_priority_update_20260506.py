# -*- coding: utf-8 -*-
from pathlib import Path

from docx import Document
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Pt, RGBColor


ROOT = Path.cwd()
DOCS = ROOT / "docs"
SOURCE = DOCS / "留迹_开发计划整合版_20260506_产品化灰度补充版.docx"
OUT = DOCS / "留迹_开发计划整合版_20260506_阶段6.5优先级修订版.docx"

ACCENT = "123A73"
LIGHT_BLUE = "EAF2FF"
LIGHT_YELLOW = "FFF7E6"
BORDER = "B7C9E8"
TEXT = "1F2937"


def east_asia(run, size=10.5, bold=False, color=None):
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(size)
    run.bold = bold
    if color:
        run.font.color.rgb = RGBColor.from_string(color)


def paragraph(doc, text="", size=10.5, bold=False, color=None, space_after=5, align=None):
    p = doc.add_paragraph()
    if align is not None:
        p.alignment = align
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.line_spacing = 1.12
    r = p.add_run(text)
    east_asia(r, size=size, bold=bold, color=color)
    return p


def heading(doc, text, level=1):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(12 if level == 1 else 8)
    p.paragraph_format.space_after = Pt(6)
    r = p.add_run(text)
    east_asia(r, size=18 if level == 1 else 14, bold=True, color=ACCENT)
    return p


def shade(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def margins(cell, top=120, start=120, bottom=120, end=120):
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


def cell_text(cell, text, bold=False, size=8.8, color=None, align=None):
    cell.text = ""
    p = cell.paragraphs[0]
    p.paragraph_format.line_spacing = 1.08
    if align is not None:
        p.alignment = align
    r = p.add_run(str(text))
    east_asia(r, size=size, bold=bold, color=color)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
    margins(cell)


def borders(table, color=BORDER):
    tbl_pr = table._tbl.tblPr
    tbl_borders = tbl_pr.find(qn("w:tblBorders"))
    if tbl_borders is None:
        tbl_borders = OxmlElement("w:tblBorders")
        tbl_pr.append(tbl_borders)
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = tbl_borders.find(qn("w:" + edge))
        if el is None:
            el = OxmlElement("w:" + edge)
            tbl_borders.append(el)
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), "6")
        el.set(qn("w:space"), "0")
        el.set(qn("w:color"), color)


def set_widths(table, widths):
    for row in table.rows:
        for i, width in enumerate(widths):
            if i < len(row.cells):
                row.cells[i].width = width


def table(doc, headers, rows, widths=None, header_fill=LIGHT_BLUE, font_size=8.6):
    tbl = doc.add_table(rows=1, cols=len(headers))
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = True
    borders(tbl)
    for idx, h in enumerate(headers):
        cell = tbl.rows[0].cells[idx]
        shade(cell, header_fill)
        cell_text(cell, h, bold=True, color=ACCENT, size=9.5, align=WD_ALIGN_PARAGRAPH.CENTER)
    for row in rows:
        cells = tbl.add_row().cells
        for idx, value in enumerate(row):
            align = WD_ALIGN_PARAGRAPH.CENTER if idx in (0, 1) else None
            cell_text(cells[idx], value, size=font_size, align=align)
    if widths:
        set_widths(tbl, widths)
    paragraph(doc, "", size=4, space_after=2)
    return tbl


def callout(doc, title, body, fill=LIGHT_YELLOW):
    tbl = doc.add_table(rows=1, cols=1)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    borders(tbl, color="D6B35A")
    c = tbl.cell(0, 0)
    shade(c, fill)
    c.text = ""
    p = c.paragraphs[0]
    p.paragraph_format.space_after = Pt(3)
    r = p.add_run(title)
    east_asia(r, size=11, bold=True, color=ACCENT)
    p2 = c.add_paragraph()
    p2.paragraph_format.line_spacing = 1.12
    r2 = p2.add_run(body)
    east_asia(r2, size=9.5, color=TEXT)
    margins(c, top=150, start=150, bottom=150, end=150)
    paragraph(doc, "", size=4, space_after=2)


def update_cover_metadata(doc):
    for tbl in doc.tables[:4]:
        for row in tbl.rows:
            for cell in row.cells:
                if "2026-05-06 产品化灰度补充版" in cell.text:
                    cell.text = cell.text.replace("2026-05-06 产品化灰度补充版", "2026-05-06 阶段6.5优先级修订版")
                    for p in cell.paragraphs:
                        for r in p.runs:
                            east_asia(r, size=10.5)


doc = Document(SOURCE)
update_cover_metadata(doc)

doc.add_page_break()
heading(doc, "19. 阶段 6.5 优先级修订：先收风险，再做体验", 1)
paragraph(
    doc,
    "本轮外部反馈的核心价值，是把阶段 6.5 从“大而全的安全加固清单”拆成可执行优先级。阶段 6.5 仍然是进入阶段 7 UI 重构前的门槛，但不再要求一次性完成所有长期治理能力。",
)

callout(
    doc,
    "修订原则",
    "阶段 6.5A 解决会直接影响账号安全、数据边界、接口稳定和后续灰度的基础问题；阶段 6.5B 解决市场验证前必须具备的运维、反馈和内容处理能力；阶段 6.5C 放到公测前完成，避免过早引入 KMS、全量内容审核、备份加密等复杂度。",
)

heading(doc, "19.1 阶段 6.5A：进入阶段 7 前必须完成", 2)
table(
    doc,
    ["优先级", "事项", "开发要求", "验收标准"],
    [
        ["P0", "Refresh Token 轮换", "每次刷新后旧 Refresh Token 立即失效，签发新 Refresh Token；旧 token 再次使用视为疑似泄露。", "旧 Refresh Token 复用返回 AUTH_INVALID_REFRESH_TOKEN；疑似复用时当前用户所有 session 被 revoke。"],
        ["P0", "账号注销基础流程", "新增账号注销入口和后端软删除策略；注销后禁止登录，用户资料进入脱敏状态。", "用户可发起注销；注销后不能登录；数据库可区分 active、pending_deletion、deleted。"],
        ["P0", "上传文件头魔数校验", "后端按文件头、MIME、大小、像素上限、数量进行二次校验，不信任客户端声明。", "伪装成 jpg/png 的非图片文件上传失败；超大小、超数量返回明确错误码。"],
        ["P0", "错误码字典", "建立稳定错误码表，Android 不再依赖自然语言判断业务分支。", "验证码错误、Token 过期、无权限、重复点赞、上传失败等均返回明确 code。"],
        ["P0", "日志审计与脱敏", "登录、注销、发帖、删帖、举报、封禁、上传等关键操作写审计日志；手机号、验证码、Token 不得明文入日志。", "日志包含 requestId、userId、event、result；看不到完整手机号、验证码和 Token。"],
        ["P0", "游标分页接口", "帖子、评论列表从 page/size 演进为 cursor/limit，返回 nextCursor。", "新增帖子或评论时列表不重复、不漏读；旧参数可短期兼容或明确废弃。"],
        ["P0", "灰度基础能力", "提前实现 feature_flags 与 gray_tag/gray_level，为阶段 7 UI 重构和后续公测打基础。", "后端可按用户开关功能；日志能区分灰度用户和普通用户。"],
        ["P0", "标准化测试用例", "把阶段验收标准转成可执行测试清单，覆盖 Token、注销、上传、分页、数据隔离和灰度开关。", "每项 P0 均有步骤、预期结果和失败处理；阶段结束前逐条打勾。"],
    ],
    widths=[0.7, 1.25, 3.05, 3.0],
)

heading(doc, "19.2 阶段 6.5B：市场验证前完成", 2)
table(
    doc,
    ["优先级", "事项", "开发要求", "验收标准"],
    [
        ["P1", "App 内反馈入口", "在 App 内提供反馈入口，自动附带设备型号、系统版本、App 版本、用户 ID、requestId 或最近错误摘要。", "种子用户反馈问题时，不需要手动描述机型和版本；后台能定位对应日志。"],
        ["P1", "账号注销增强", "补齐恢复期、最终硬删除计划、MinIO/对象存储资源清理队列。", "注销用户公开资料不可见；头像和帖子图片进入待清理队列。"],
        ["P1", "异地备份到 COS", "在本地服务器备份之外，将数据库备份同步到腾讯云 COS 或等价对象存储。", "服务器硬盘损坏时，仍能从 COS 下载最近备份恢复。"],
        ["P1", "内容安全字段预留", "posts/comments 增加 review_status；举报、隐藏、删除、恢复流程与后台队列预留。", "违规内容可进入 pending/rejected/approved 状态，后续可接腾讯云/阿里云审核 API。"],
        ["P1", "后台应急接口", "预留封禁用户、批量隐藏内容、批量删除违规内容的管理接口，普通用户不可调用。", "管理员可在突发违规传播时快速阻断内容扩散。"],
        ["P1", "监控指标定义", "明确服务器、容器、接口和业务指标，并形成告警阈值表。", "CPU/内存/磁盘、容器健康、注册登录成功率、上传成功率、同步失败率、接口错误率均有阈值。"],
    ],
    widths=[0.7, 1.4, 3.1, 2.8],
)

heading(doc, "19.3 阶段 6.5C：公测前完成", 2)
table(
    doc,
    ["优先级", "事项", "开发要求", "验收标准"],
    [
        ["P2", "隐私政策和用户协议", "阶段 7 形成初稿，公测前完成律师或专业人士审核。", "首次打开、注册登录、完整相册同步、云端备份前均有清晰告知和同意记录。"],
        ["P2", "真实内容安全 API", "接入腾讯云/阿里云文本与图片审核，支持先审后发或先发后审策略开关。", "敏感文本、违规图片能够自动进入拦截或待审核队列。"],
        ["P2", "密钥管理升级", "JWT_SECRET、手机号加密密钥、备份加密密钥不得硬编码；公测前评估腾讯云 KMS。", "代码和 Git 中不出现生产密钥；密钥可轮换，有替换记录。"],
        ["P2", "手机号加密策略", "先实现手机号 hash 与日志脱敏；公测前根据查询需求决定是否上 AES-256-GCM 应用层加密。", "拖库后不能直接读出完整手机号；业务查询路径仍可用。"],
        ["P2", "备份加密", "数据库备份文件进入异地存储前加密，恢复时需密钥。", "下载备份文件无法直接读取明文数据；恢复演练可成功解密恢复。"],
        ["P2", "孤岛图片清理", "定期清理无引用图片、旧头像、已删除帖子的不可访问图片。", "MinIO/COS 中没有长期无限增长的无主对象；删除内容的图片不可公开访问。"],
    ],
    widths=[0.7, 1.35, 3.15, 2.8],
)

heading(doc, "20. 监控、告警与备份指标补充", 1)
table(
    doc,
    ["类别", "指标", "建议阈值", "处理动作"],
    [
        ["服务器", "CPU 使用率", "持续 10 分钟 > 80%", "检查异常任务、Docker 容器负载；必要时扩容。"],
        ["服务器", "内存使用率", "持续 10 分钟 > 85%", "检查 JVM、PostgreSQL、MinIO；必要时增加 swap 或升级实例。"],
        ["服务器", "磁盘使用率", "> 80% 告警，> 90% 紧急", "清理无主图片、旧日志、旧镜像；确认备份策略。"],
        ["容器", "backend/postgres/minio/nginx 健康状态", "容器退出或 unhealthy", "自动重启并通知；检查最近部署和日志。"],
        ["接口", "核心接口错误率", "5 分钟内 > 1%", "暂停灰度放量；定位登录、上传、同步接口异常。"],
        ["接口", "P95 响应时间", "核心接口 > 1s", "检查慢查询、上传链路和服务器负载。"],
        ["业务", "注册/登录成功率", "异常下降", "检查短信、验证码、Token、后端连接。"],
        ["业务", "照片上传成功率", "< 95%", "检查文件限制、MinIO、网络、Android 上传逻辑。"],
        ["业务", "照片同步失败率", "> 5%", "检查权限、后台任务、对象存储和接口错误。"],
        ["备份", "每日备份生成与异地同步", "24 小时内无新备份即告警", "立即手动备份；检查 COS 凭证和磁盘。"],
    ],
    widths=[1.0, 2.0, 1.8, 3.2],
)

heading(doc, "21. 阶段验收转测试用例的纪律", 1)
paragraph(
    doc,
    "从阶段 6.5 起，每个验收标准必须转成可执行测试用例。测试用例不要求一开始完全自动化，但必须具备固定步骤、输入数据、预期结果和失败处理。否则很容易出现“文档上完成，真实边界没测”的假完成。",
)
table(
    doc,
    ["测试主题", "必须覆盖的场景", "验收证据"],
    [
        ["Token 安全", "正常刷新、旧 Refresh Token 复用、退出登录后刷新、多个设备 session。", "Swagger/Postman 结果、数据库 session 状态、后端日志。"],
        ["账号注销", "发起注销、注销后登录、恢复期状态、公开资料不可见、对象资源待清理。", "接口返回、users 表字段、App 行为截图。"],
        ["上传安全", "正常图片、伪造 MIME、超大小、超数量、非图片文件、异常后重试。", "接口错误码、MinIO 是否写入、日志 requestId。"],
        ["分页一致性", "列表加载期间新增帖子/评论、刷新、加载更多、重复或漏读检查。", "前端截图、接口 nextCursor、数据库对照。"],
        ["数据隔离", "A/B 账号切换、退出登录、同步任务未完成时切换、未归属照片处理。", "App 截图、Room 数据、后端接口返回。"],
        ["灰度开关", "普通用户不可见新功能，灰度用户可见；关闭开关后入口消失。", "用户标签、接口配置、App 截图。"],
        ["日志脱敏", "验证码、手机号、Token、上传失败、举报、封禁。", "日志样本中无完整敏感信息。"],
    ],
    widths=[1.4, 4.0, 2.6],
)

callout(
    doc,
    "执行口径",
    "阶段 6.5A 未通过，不进入阶段 7；阶段 6.5B 未通过，不进行市场验证；阶段 6.5C 未通过，不进行公开公测。这个拆法可以避免安全、合规和运维问题拖到用户量上来之后再补。",
)

doc.save(OUT)
print(OUT)
