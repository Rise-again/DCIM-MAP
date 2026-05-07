from pathlib import Path

from docx import Document
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor


OUT = Path(r"C:\Users\Rise again\Desktop\DCIM MAP\docs\留迹_开发计划整合版_20260506.docx")

ACCENT_DARK = "123A73"
LIGHT = "EAF2FF"
LIGHT_GREEN = "EAF7F0"
LIGHT_YELLOW = "FFF7E6"
BORDER = "B7C9E8"
TEXT = "1F2937"
MUTED = "6B7280"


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


def cell_text(cell, text, bold=False, color=None, size=9.2, align=None):
    cell.text = ""
    p = cell.paragraphs[0]
    if align is not None:
        p.alignment = align
    run = p.add_run(str(text))
    run.bold = bold
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(size)
    if color:
        run.font.color.rgb = RGBColor.from_string(color)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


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


def set_widths(table, values):
    for row in table.rows:
        for index, width in enumerate(values):
            if index < len(row.cells):
                row.cells[index].width = Inches(width)


def add_table(doc, headers, rows, widths=None, fill=LIGHT, size=8.5):
    table = doc.add_table(rows=1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = True
    for index, header in enumerate(headers):
        cell = table.rows[0].cells[index]
        cell_text(cell, header, bold=True, color=ACCENT_DARK, size=9.2, align=WD_ALIGN_PARAGRAPH.CENTER)
        shade(cell, fill)
        margins(cell, 150, 120, 150, 120)
    for row in rows:
        cells = table.add_row().cells
        for index, value in enumerate(row):
            align = WD_ALIGN_PARAGRAPH.CENTER if index == 0 or str(value) in {
                "已完成", "部分完成", "未完成", "待执行", "高", "中", "低"
            } else WD_ALIGN_PARAGRAPH.LEFT
            cell_text(cells[index], value, size=size, align=align)
            margins(cells[index], 120, 120, 120, 120)
    borders(table)
    if widths:
        set_widths(table, widths)
    doc.add_paragraph()
    return table


def add_para(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(5)
    p.paragraph_format.line_spacing = 1.15
    run = p.add_run(text)
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(10.5)
    return p


def add_bullets(doc, items):
    for item in items:
        p = doc.add_paragraph(style="List Bullet")
        p.paragraph_format.space_after = Pt(3)
        p.paragraph_format.line_spacing = 1.12
        run = p.add_run(item)
        run.font.name = "Microsoft YaHei"
        run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        run.font.size = Pt(10)


def add_heading(doc, text, level=1):
    p = doc.add_heading(text, level)
    for run in p.runs:
        run.font.name = "Microsoft YaHei"
        run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        run.font.color.rgb = RGBColor.from_string(ACCENT_DARK if level <= 2 else TEXT)
    return p


def add_callout(doc, title, body, fill=LIGHT_YELLOW):
    table = doc.add_table(rows=1, cols=1)
    cell = table.cell(0, 0)
    shade(cell, fill)
    margins(cell, 180, 220, 180, 220)
    p = cell.paragraphs[0]
    r = p.add_run(title)
    r.bold = True
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(10.5)
    r.font.color.rgb = RGBColor.from_string(ACCENT_DARK)
    p2 = cell.add_paragraph()
    r2 = p2.add_run(body)
    r2.font.name = "Microsoft YaHei"
    r2._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r2.font.size = Pt(10)
    borders(table, "D7E3F8")
    doc.add_paragraph()


def build_doc():
    doc = Document()
    section = doc.sections[0]
    section.top_margin = Inches(0.72)
    section.bottom_margin = Inches(0.72)
    section.left_margin = Inches(0.72)
    section.right_margin = Inches(0.72)

    for name, size in (("Normal", 10.5), ("Title", 25), ("Heading 1", 17), ("Heading 2", 13), ("Heading 3", 11.5)):
        style = doc.styles[name]
        style.font.name = "Microsoft YaHei"
        style._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        style.font.size = Pt(size)
        if name != "Normal":
            style.font.color.rgb = RGBColor.from_string(ACCENT_DARK)

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("留迹")
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(34)
    r.bold = True
    r.font.color.rgb = RGBColor.from_string(ACCENT_DARK)

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("账号系统、社群功能与产品化开发计划整合版")
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(20)
    r.bold = True

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("本地优先开发 · 云端同构部署 · 分阶段验收 · 安全合规补强 · 市场验证与公测路线")
    r.font.name = "Microsoft YaHei"
    r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    r.font.size = Pt(11)
    r.font.color.rgb = RGBColor.from_string(MUTED)

    add_callout(
        doc,
        "当前版本结论",
        "阶段 0-6 已完成基础能力、云端部署和稳定性加固。下一步不建议直接继续堆新功能，而应插入阶段 6.5，补齐账号安全、个人信息保护、内容安全、错误码、迁移回退、审计日志与工程纪律，然后再进入 UI 重构和产品化阶段。",
        LIGHT,
    )
    add_table(
        doc,
        ["项目", "内容"],
        [
            ["文档版本", "2026-05-06 整合版"],
            ["适用项目", "留迹 Map-based Photo Gallery / MapPhotoApp"],
            ["当前状态", "阶段 6：稳定性加固已云端部署并验收，Git 已存档"],
            ["下一阶段", "阶段 6.5：安全、合规与长期运维补强"],
            ["重要说明", "本文档为产品与工程计划，不构成法律意见；正式上架、隐私合规和知识产权事项建议在关键节点咨询专业人士。"],
        ],
        [1.35, 5.7],
        LIGHT_GREEN,
        9.2,
    )
    doc.add_page_break()

    add_heading(doc, "1. 当前状态与核心结论", 1)
    add_para(
        doc,
        "留迹已经从最初的地图相册 MVP，推进到具备 Android 客户端、Ktor 后端、PostgreSQL、MinIO、Docker Compose、腾讯云部署、账号登录、社群发帖/评论/点赞/图片上传等核心链路的可运行系统。",
    )
    add_bullets(
        doc,
        [
            "Android 端已具备：启动页、登录页、五栏主界面、高德地图、系统相册同步、照片点位聚合、CameraX 拍照、前台持续定位、账号登录、社群页面。",
            "后端已具备：手机号验证码登录、微信/QQ 模拟授权绑定手机号、JWT Access Token、Refresh Token、用户 session、社群帖子/评论/点赞/举报、图片上传、统一响应、OpenAPI/Swagger。",
            "云端已具备：腾讯云 CVM、Docker Compose、PostgreSQL、MinIO、Nginx、/health、备份脚本、部署验证脚本。",
            "阶段 6 已验证：云端 /health 返回 6-stability-hardening，基础服务正常。",
        ],
    )
    add_callout(
        doc,
        "路线调整",
        "阶段 7 原本准备进入产品化 UI 重构。但经过安全、合规、长期迭代风险复盘后，应先执行阶段 6.5。这个阶段不是新增花哨功能，而是把系统从“能跑”补强到“敢让真实用户试用”。",
    )

    add_heading(doc, "2. 总体架构原则", 1)
    add_bullets(
        doc,
        [
            "本地优先、云端同构：本地开发使用 Docker Compose 运行后端、数据库、对象存储；云端使用同结构部署，降低环境差异。",
            "App 不直连数据库：Android 只访问后端 API，数据库、对象存储、短信密钥、第三方登录 Secret 永不进入客户端。",
            "先跑通核心业务，再接真实第三方：微信/QQ 真实登录、真实短信、域名 HTTPS 等放到公测前逐步接入。",
            "每阶段必须有验收标准：不以“代码写完”为完成，而以“可启动、可验证、可回滚、可解释”为完成。",
            "每阶段结束 Git 存档：阶段名作为提交信息或 tag，保证能回滚和追踪。",
        ],
    )

    add_heading(doc, "3. 技术栈与当前部署形态", 1)
    add_table(
        doc,
        ["层级", "当前方案", "后续演进"],
        [
            ["Android 客户端", "Kotlin + Jetpack Compose + Room + CameraX + 高德地图 SDK", "UI 重构、权限体验重做、真实微信/QQ 登录、上传进度与离线状态优化"],
            ["后端 API", "Ktor + Kotlin + OpenAPI/Swagger", "错误码字典、契约测试、管理后台、内容安全服务接入"],
            ["数据库", "PostgreSQL 容器部署在腾讯云 CVM", "用户量上来后迁移到云数据库 PostgreSQL"],
            ["对象存储", "MinIO 容器部署在同一台服务器", "迁移到腾讯云 COS/阿里 OSS + CDN"],
            ["部署", "单机 Docker Compose", "先保留单机方案，后续再考虑托管数据库、对象存储、负载均衡或 K8s"],
            ["安全", "JWT、Refresh Token、基础限流、上传大小限制、备份脚本", "Token 复用检测、设备风控、日志审计、内容审核、加密备份、CI"],
        ],
        [1.15, 2.7, 3.2],
        size=8.6,
    )

    add_heading(doc, "4. 阶段路线总览", 1)
    add_table(
        doc,
        ["阶段", "主题", "状态", "核心验收"],
        [
            ["0", "数据库环境和基础表", "已完成", "Docker Compose 一键启动；PostgreSQL/MinIO/后端健康检查可用；迁移脚本创建表。"],
            ["1", "账号系统后端本地跑通", "已完成", "验证码、手机号注册/登录、模拟第三方绑定、Token、退出登录可验证。"],
            ["2", "Android 对接后端登录", "已完成", "手机端真实调用后端；Token 保存与刷新；退出登录；网络错误提示。"],
            ["2.5", "账号数据隔离与本地照片归属", "已完成", "A/B 账号照片隔离；未归属旧照片需用户确认；退出可清理当前账号本地数据。"],
            ["3", "社群后端本地跑通", "已完成", "发帖、上传、评论、点赞、举报、分页均可通过接口验证。"],
            ["4", "Android 社群页面接入", "已完成", "手机端可登录、发帖、传图、评论、点赞、刷新社群。"],
            ["5", "云端部署与真实服务联调", "部分完成", "已完成云端基础联通；域名/HTTPS/真实短信/真实微信QQ仍作为后续项。"],
            ["6", "稳定性与上线前加固", "已完成", "云端 stage=6-stability-hardening；限流、上传限制、备份、健康检查、Android 回归通过。"],
            ["6.5", "安全、合规与长期运维补强", "待执行", "账号注销、Token 复用检测、内容安全、错误码、审计日志、迁移回退、CI 等补齐。"],
            ["7-12", "产品化、后台、公测、商业化", "待规划执行", "UI 重构、管理后台、市场验证、公测、收费、推广、版权与长期迭代。"],
        ],
        [0.55, 1.5, 1.0, 3.95],
        size=8.1,
    )

    doc.add_page_break()
    add_heading(doc, "5. 阶段 0-6 已完成能力与回归基线", 1)
    add_para(doc, "以下内容用于记录当前工程基线。后续任何大改动，都应保证这些能力不回退。")
    add_table(
        doc,
        ["模块", "已实现能力", "回归验收要点"],
        [
            ["账号登录", "手机号验证码注册/登录、微信/QQ 模拟授权、绑定手机号、Access/Refresh Token、退出登录。", "App 可登录；刷新 token 可用；退出后 refresh 失效；错误码稳定返回。"],
            ["本地数据隔离", "照片表带 ownerUserId；未归属旧照片不展示；A/B 账号隔离；切换账号取消同步任务。", "A 账号照片 B 不可见；旧照片须确认归属；退出清空 UI 状态。"],
            ["地图相册", "高德地图、定位、系统相册同步、EXIF 定位、近时刻定位补点、同位置照片聚合。", "系统相机拍照后 synced/pinned 增长；同位置多照片可聚合查看。"],
            ["社群", "帖子、图片、评论、点赞、取消点赞、举报、分页、作者基础信息。", "手机端可完整跑通发布、查看、互动、图片显示。"],
            ["云端", "腾讯云单机部署，Nginx 暴露 80，PostgreSQL/MinIO 内网容器，健康检查正常。", "手机不插线也能访问云端；浏览器打开 http://159.75.159.141/health 正常。"],
            ["稳定性", "基础限流、上传大小/数量限制、备份脚本、部署验证脚本、requestId。", "阶段 6 验收脚本通过；备份文件可生成；异常不崩溃。"],
        ],
        [1.05, 3.0, 3.0],
        size=8.6,
    )

    doc.add_page_break()
    add_heading(doc, "6. 阶段 6.5：安全、合规与长期运维补强", 1)
    add_para(doc, "阶段 6.5 是当前最优先阶段。它的目标不是继续堆 UI 或新功能，而是在真实用户试用前，把账号安全、数据合规、内容安全、运维恢复和工程纪律补齐。")

    sections = [
        ("6.1 账号与 Token 安全", [
            ["Refresh Token 轮换", "每次刷新后旧 Refresh Token 立即失效，签发新的 Refresh Token。", "旧 Refresh Token 再次使用返回 AUTH_INVALID_REFRESH_TOKEN。"],
            ["复用检测", "已失效 Refresh Token 被再次使用时，判断为疑似泄露并吊销该用户所有设备会话。", "复用旧 token 后，当前用户所有 session 均 revoked。"],
            ["JWT 明确化", "Access Token 采用 HS256 JWT，payload 只放 userId、sessionId、iat、exp、typ，不放手机号等敏感信息。", "解析 JWT 时看不到手机号、验证码、密码等敏感字段。"],
            ["多设备会话", "允许多设备登录；预留 GET /sessions 和 DELETE /sessions/{id}。", "用户可查看和踢除其他设备；初期 UI 可后置，接口先设计。"],
            ["第三方账号合并", "微信/QQ 绑定手机号时，如果手机号已有账号，短信二次验证后绑定到已有账号。", "不会为同一手机号创建重复账号；oauth_accounts 指向正确 user。"],
        ]),
        ("6.2 验证码、设备风控与错误码", [
            ["设备 ID", "Android 首次启动生成 UUID，保存本地并随验证码、登录、刷新请求上报。", "后端日志/数据库能看到 deviceId。"],
            ["验证码表扩展", "phone_verification_codes 增加 device_id、ip_address、user_id 可空、scene/purpose。", "验证码记录可追溯手机号、IP、设备和场景。"],
            ["IP 获取规则", "后端优先 X-Forwarded-For，其次 X-Real-IP，最后请求来源 IP。", "Nginx 后仍能识别真实客户端 IP。"],
            ["限流维度", "按手机号、IP、设备 ID、场景组合限流。", "同号、同 IP、同设备高频请求均被限制。"],
            ["错误码字典", "建立稳定错误码表：AUTH_TOKEN_EXPIRED、SMS_CODE_INVALID、POST_RATE_LIMITED 等。", "Android 不再依赖自然语言判断业务分支。"],
        ]),
        ("6.3 个人信息保护与账号注销", [
            ["账号注销", "新增 DELETE /users/me 或 POST /users/me/delete-request，支持软删除、脱敏、恢复期、最终硬删除策略。", "用户能发起注销；注销后不能登录；个人资料和手机号按策略脱敏。"],
            ["users 表字段", "预留 deleted_at、deletion_status、deleted_reason 等字段。", "数据库可区分 active、pending_deletion、deleted。"],
            ["MinIO 资源清理", "注销后清理头像、帖子图片等对象，可先异步处理。", "注销用户公开图片 URL 不再长期可访问。"],
            ["手机号保护", "手机号至少增加 hash 字段用于唯一性和查找；后续引入 AES-256-GCM 应用层加密。", "拖库后不能直接读取完整手机号；文档明确密钥管理方式。"],
            ["Android Token 安全存储", "Refresh Token / Access Token 使用 EncryptedSharedPreferences 或 Android Keystore。", "普通 SharedPreferences 中无明文 token。"],
            ["备份加密", "数据库备份文件不得长期明文裸放；后续使用加密归档。", "备份下载后需要密钥才能恢复读取。"],
        ]),
        ("6.4 社群接口、分页和数据一致性", [
            ["游标分页", "帖子列表从 page/size 演进为 cursor/limit，返回 nextCursor；评论列表同理。", "新增帖子时列表不重复、不漏读。"],
            ["统计冗余", "posts 保留 like_count/comment_count；comments 保留 like_count。", "列表接口不依赖每次 count()。"],
            ["点赞索引", "likes 保留 UNIQUE(user_id,target_type,target_id)，并增加 INDEX(target_type,target_id)。", "重复点赞不重复计数，目标点赞查询高效。"],
            ["公开用户资料", "新增 GET /users/{id}，只返回昵称、头像、简介、公开统计。", "帖子作者、评论作者资料可独立查询。"],
            ["二级回复", "评论只支持一级评论和对一级评论的回复，不支持无限嵌套。", "parentId 指向同一帖子内一级评论；错误 parentId 返回明确错误。"],
            ["举报规范", "举报者为当前登录用户 reporter_id，目标类型枚举限定 post/comment。", "举报记录可追溯，重复举报同一目标不产生多条。"],
        ]),
        ("6.5 内容安全、图片生命周期与上传安全", [
            ["上传二次校验", "后端校验 MIME、大小、数量、文件头魔数、像素上限，不信任客户端。", "伪装成 jpg 的非图片文件上传失败。"],
            ["内容审核预留", "posts/comments 增加 review_status；预留腾讯云/阿里云文本和图片审核接口。", "帖子/评论能进入 pending/approved/rejected 状态。"],
            ["审核策略开关", "支持先发后审和先审后发配置，MVP 可先发后审但必须能下架。", "违规内容可被隐藏或删除。"],
            ["图片删除联动", "帖子软删除时 post_images 同步软删除或解引用；后台任务清理孤岛图片。", "删除帖子后图片不再被公开访问或长期占用存储。"],
            ["头像更新清理", "用户更新头像后旧头像进入待清理队列。", "MinIO/OSS 中没有无限堆积的旧头像。"],
            ["举报闭环", "举报进入后台处理队列，管理员可处理。", "举报状态可从 pending 变为 resolved/rejected。"],
        ]),
        ("6.6 运维、日志、健康检查与迁移纪律", [
            ["Docker Compose 边界", "文档明确当前为初期单机部署，不是高可用生产架构。", "后续升级路线写明云数据库、对象存储、CDN、负载均衡。"],
            ["MinIO 健康检查", "/health 不只检查数据库，还检查对象存储连接和 bucket 权限。", "/health 能显示 database=up、objectStorage=up/configured。"],
            ["日志审计", "使用 requestId 串联日志；登录、注销、删帖、举报、封禁输出审计日志。", "日志中能追踪关键操作，且不泄露验证码、Token、手机号明文。"],
            ["JSON 日志预留", "后续日志格式向 JSON 演进，方便接入 ELK/云日志。", "日志字段包含 level、time、requestId、event、userId。"],
            ["备份与 RTO", "初期 pg_dump，每日备份，保留 7 天；RTO 暂定 2 小时内；每季度恢复演练。", "备份文件可恢复，恢复后 /health 和基础数据正常。"],
            ["迁移回退策略", "Flyway 脚本前向兼容；破坏性修改先备份，采用新增字段、双写、清理旧字段的多阶段迁移。", "不得在无备份下直接改列类型或删除关键字段。"],
            ["CI 与分支纪律", "最小 CI 包含后端编译/测试、Android 编译、迁移检查；每阶段 Git 存档。", "任意阶段可回滚，编译错误不会进入阶段存档。"],
        ]),
    ]
    for title, rows in sections:
        add_heading(doc, title, 2)
        add_table(doc, ["事项", "开发要求", "验收标准"], rows, [1.35, 3.45, 2.35], size=8.15)

    add_heading(doc, "6.7 阶段 6.5 完成标准", 2)
    add_bullets(
        doc,
        [
            "Token 轮换、复用检测、设备 ID、验证码风控、错误码字典完成并通过接口验收。",
            "账号注销、用户数据脱敏、MinIO 资源清理策略完成最小闭环。",
            "图片上传具备文件头和像素级校验，内容安全字段和审核状态预留完成。",
            "社群列表切换为游标分页或至少完成接口兼容方案。",
            "日志、审计、备份、健康检查、迁移回退纪律写入文档并有脚本或接口验证。",
            "阶段 6.5 Git 存档完成，之后才能正式进入阶段 7 UI 重构。",
        ],
    )

    doc.add_page_break()
    add_heading(doc, "7. 后续产品化路线：阶段 7-12", 1)
    add_table(
        doc,
        ["阶段", "主题", "开发重点", "验收标准"],
        [
            ["7", "产品定位与 UI 重构", "爆改 UI，移除占位功能，重构首页、地图相册、照片详情、同城足迹、我的页面。", "用户 30 秒能理解“把照片变成可回看的生活地图”；所有入口有真实功能或明确禁用。"],
            ["8", "管理后台 MVP", "管理员登录、用户管理、内容管理、举报处理、基础数据。", "管理员可封禁、删帖、处理举报；后台接口普通用户不可调用。"],
            ["9", "安全合规与运营基础", "域名 HTTPS、隐私政策、内容审核、日志告警、备份演练。", "公网只开放必要端口；App 使用 HTTPS；敏感配置不进 Git。"],
            ["10", "小范围市场验证", "找 20-50 名种子用户验证核心价值，不追求大流量。", "至少 20 人完成核心流程，10 人反馈，7 日内有人主动回访。"],
            ["11", "公测准备", "真实微信/QQ 登录、用户协议、隐私政策、反馈渠道、风险处理方案。", "微信/QQ 测试环境跑通；举报删除封禁闭环；公测规模和渠道明确。"],
            ["12", "商业化与增长", "探索云备份容量、高级回忆卡、足迹报告、隐私空间等收费点。", "形成真实案例、付费假设、免费/付费边界和低成本推广路径。"],
        ],
        [0.6, 1.45, 3.0, 2.4],
        size=8.05,
    )

    add_heading(doc, "8. 市场验证、公测与收费策略", 1)
    add_para(doc, "市场验证、公测和收费不是同一件事，必须分开处理。")
    add_table(
        doc,
        ["事项", "定义", "当前建议"],
        [
            ["市场验证", "小范围找目标用户确认痛点是否真实、是否愿意持续使用。", "阶段 10 执行，先找 20-50 名种子用户。"],
            ["公测", "更大范围开放真实用户使用，前提是安全、合规、后台、反馈和运维可承受。", "阶段 11 执行，微信/QQ 真实登录可放在公测前接入。"],
            ["收费", "在用户确认产品有价值、数据可信、功能稳定后再尝试商业化。", "阶段 12 再验证，不建议 MVP 刚能跑就收费。"],
            ["低成本推广", "不买大广告，优先真实使用案例、校园/城市探索/旅行记录场景传播。", "先通过小红书、朋友圈、微信群、B站/抖音真实故事获取反馈。"],
        ],
        [1.2, 3.0, 2.9],
        size=8.5,
    )

    add_heading(doc, "9. 云资源与数据库演进策略", 1)
    add_bullets(
        doc,
        [
            "当前 2C2G/2C4G 云服务器适合跑通流程和早期测试；后续推荐 2C4G 或 4C4G 作为稳定开发/小规模公测配置。",
            "当前 PostgreSQL 和 MinIO 与后端同机部署，省钱且便于验证，但不是长期最佳方案。",
            "用户量、图片量、访问量上来后，优先迁移对象存储到 COS/OSS，再考虑数据库迁移到云数据库。",
            "云数据库不是马上必须购买；当开始公测、数据有真实价值且需要高可用备份时，再迁移更合理。",
            "迁移前必须完成备份、恢复演练和 App 后端地址配置切换方案。",
        ],
    )

    add_heading(doc, "10. 知识产权、版权与证据链策略", 1)
    add_para(doc, "地图相册这种功能方向本身很难被单独垄断，保护重点不是“别人不能做类似功能”，而是保护你的原创代码、UI 表达、品牌、素材授权、产品文档和版本证据链。")
    add_table(
        doc,
        ["保护对象", "建议动作", "最佳时间点"],
        [
            ["商标/品牌", "查询并申请“留迹”相关商标，避免后期品牌被抢注。", "MVP 基本成型、准备市场验证前后。"],
            ["软件著作权", "整理代码、说明书、截图，申请软件著作权。", "MVP 功能闭环后、正式公测前。"],
            ["UI 与素材", "保留 Figma 源文件、导出图、生成记录，确认字体/图标/Logo 可商用。", "UI 重构完成后立即整理。"],
            ["专利", "仅当有明确技术方案，如照片定位补点、轨迹匹配、隐私同步算法，再考虑申请。", "市场验证后，确认方案有商业价值再投入。"],
            ["证据链", "Git commit/tag、设计稿版本、需求文档、发布包、截图、邮件/时间戳归档。", "从现在开始持续做。"],
        ],
        [1.3, 3.55, 2.25],
        size=8.4,
    )
    add_callout(
        doc,
        "关于 Codex / Figma / 外部工具记录",
        "正式软著或版权材料通常不需要提交 Codex 对话记录、浏览器历史或 Figma 在线访问记录。更稳妥的做法是提交代码文件、设计截图、产品说明、版本提交记录和可运行软件截图。涉及网络合规或法律风险的问题，不把工具使用记录作为核心证明材料。",
    )

    add_heading(doc, "11. 风险登记表", 1)
    add_table(
        doc,
        ["风险", "等级", "触发场景", "控制措施"],
        [
            ["用户数据串号", "高", "切换账号、同步任务未取消、未归属旧照片误展示。", "ownerUserId 强制过滤；同步任务绑定 activeUserId；旧照片确认归属。"],
            ["Refresh Token 泄露", "高", "设备被盗、Token 被复制。", "Refresh 轮换、复用检测、踢除所有设备、Android 安全存储。"],
            ["内容违规", "高", "用户发布敏感文本/图片。", "内容审核、举报、后台删除、review_status。"],
            ["拖库泄露手机号", "高", "数据库或备份文件泄露。", "手机号哈希/加密、备份加密、日志脱敏。"],
            ["云端部署单点故障", "中", "单机宕机、磁盘满、Docker 异常。", "备份、恢复演练、监控、后续云数据库/对象存储迁移。"],
            ["图片存储成本膨胀", "中", "删除帖子后图片仍保留，头像旧资源堆积。", "图片生命周期管理、孤岛对象清理任务。"],
            ["分页重复漏读", "中", "社群内容频繁新增时 offset 分页错位。", "游标分页、nextCursor。"],
            ["版本升级失败", "中", "数据库迁移失败或破坏性改表。", "前向兼容迁移、备份、分阶段双写、禁止无备份破坏性迁移。"],
        ],
        [1.55, 0.65, 2.55, 2.55],
        size=8.0,
    )

    add_heading(doc, "12. 近期执行顺序", 1)
    add_table(
        doc,
        ["顺序", "任务", "完成标志"],
        [
            ["1", "执行阶段 6.5，补齐安全、合规、错误码、上传校验、注销、日志和迁移纪律。", "阶段 6.5 验收文档通过，Git 存档。"],
            ["2", "重新梳理 UI 信息架构，删除或隐藏占位功能，准备阶段 7 设计稿。", "首页、地图相册、社群、我的页面原型可评审。"],
            ["3", "完成管理后台 MVP 方案，再实现最小后台。", "管理员可处理用户、帖子、评论、举报。"],
            ["4", "组织 20-50 人小范围市场验证。", "形成真实反馈清单和是否公测判断。"],
            ["5", "公测前接入真实微信/QQ、协议、隐私政策、内容安全和反馈渠道。", "具备小规模真实用户开放条件。"],
        ],
        [0.65, 4.25, 2.2],
        size=8.4,
    )

    doc.add_page_break()
    add_heading(doc, "附录 A：关键参考与边界说明", 1)
    add_bullets(
        doc,
        [
            "个人信息保护法涉及个人信息删除、注销、处理者义务等要求；正式上线前应结合实际业务和专业意见完善隐私政策。",
            "GDPR Article 17 提供“删除权/被遗忘权”参考，若未来服务海外用户，需要额外做跨境和地区合规评估。",
            "当前 Docker Compose 是初期单机部署方案，不能等同于完整生产高可用架构。",
            "微信/QQ 真实登录因开放平台门槛、包名签名、验证文件、审核流程，安排到公测前接入。",
            "本文档中的安全、版权、合规建议用于产品工程规划，不替代律师、等保、安全审计或应用市场审核意见。",
        ],
    )
    add_para(doc, "参考链接：")
    add_bullets(
        doc,
        [
            "个人信息保护法：https://nmca.miit.gov.cn/zwgk/zcwj/flfg/art/2021/art_0bb3c8d9e620423fb4deeb85e1b751c5.html",
            "GDPR Article 17：https://gdpr-info.eu/art-17-gdpr/",
        ],
    )

    for section in doc.sections:
        footer = section.footer.paragraphs[0]
        footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = footer.add_run("留迹开发计划整合版 · 2026-05-06")
        r.font.name = "Microsoft YaHei"
        r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
        r.font.size = Pt(8)
        r.font.color.rgb = RGBColor.from_string(MUTED)

    for p in doc.paragraphs:
        if p.style.name.startswith("Heading"):
            p.paragraph_format.space_before = Pt(8)
            p.paragraph_format.space_after = Pt(5)
        for r in p.runs:
            r.font.name = "Microsoft YaHei"
            r._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")

    OUT.parent.mkdir(parents=True, exist_ok=True)
    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    build_doc()
