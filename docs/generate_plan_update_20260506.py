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
SOURCE = next(p for p in DOCS.glob("*.docx") if "开发计划整合版_20260506" in p.name and "产品化灰度补充版" not in p.name)
OUT = DOCS / "留迹_开发计划整合版_20260506_产品化灰度补充版.docx"

ACCENT = "123A73"
LIGHT_BLUE = "EAF2FF"
LIGHT_GREEN = "EAF7F0"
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


def cell_text(cell, text, bold=False, size=9.0, color=None, align=None):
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


def table(doc, headers, rows, widths=None, header_fill=LIGHT_BLUE, font_size=8.8):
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
            align = WD_ALIGN_PARAGRAPH.CENTER if idx == 0 else None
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
    for tbl in doc.tables[:3]:
        for row in tbl.rows:
            for cell in row.cells:
                if "2026-05-06 整合版" in cell.text:
                    cell.text = cell.text.replace("2026-05-06 整合版", "2026-05-06 产品化灰度补充版")
                    for p in cell.paragraphs:
                        for r in p.runs:
                            east_asia(r, size=10.5)


doc = Document(SOURCE)
update_cover_metadata(doc)

doc.add_page_break()
heading(doc, "13. 本轮新增评审整合结论", 1)
paragraph(
    doc,
    "本节整合最近几轮外部建议与项目讨论。处理原则是：吸收能降低真实上线风险、提升核心体验和验证效率的建议；对过早、过重或依赖大规模运营资源的建议后置；所有新增方向都必须回到阶段验收标准中。",
)

table(
    doc,
    ["建议方向", "采纳判断", "落入阶段", "处理原则"],
    [
        ["离线体验", "采纳", "阶段 7", "先支持无网查看本地照片、足迹和待同步状态；地图离线瓦片需确认高德 SDK 与服务条款后再做。"],
        ["同步设置与隐私相册", "采纳", "阶段 7", "新增同步设置页：相册选择、隐私相册排除、Wi-Fi only、同步进度、重复照片提示。"],
        ["共同足迹", "采纳但后置", "阶段 7 后半段/阶段 10", "作为差异化功能原型，不抢在主 UI 和同步体验之前。"],
        ["账号注销与数据删除", "必须采纳", "阶段 6.5", "补齐注销入口、软删除/脱敏、对象存储清理和恢复期策略。"],
        ["内容安全 API", "采纳", "阶段 6.5 预留；阶段 9/11 接入", "先补 review_status、举报闭环和后台队列，公测前接入文本/图片审核。"],
        ["监控告警", "采纳", "阶段 9", "先从健康检查、日志和备份开始，后续接 Prometheus/Grafana 或云监控。"],
        ["iOS", "后置", "阶段 9 调研；阶段 10 视验证决定", "先把 Android MVP 和市场验证跑透，避免双端拖垮节奏。"],
        ["邀请有礼/徽章/AI 故事", "作为增长与传播储备", "阶段 12", "需要先验证核心价值，再设计低成本增长玩法。"],
        ["域名、应用名、证据链", "立即低成本执行", "阶段 7 前后", "注册/预留能先做；证据链从 Git tag、文档、截图、发布包开始积累。"],
        ["开源协议清单", "采纳", "阶段 6.5/7", "梳理依赖许可证，避免误用 GPL 类修改代码；形成 NOTICE/THIRD_PARTY 清单。"],
    ],
    widths=[1.3, 1.1, 1.35, 3.15],
)

callout(
    doc,
    "新增优先级结论",
    "下一步仍然不是继续堆功能，而是先完成阶段 6.5：账号安全、合规、上传校验、错误码、日志审计、迁移回滚和灰度发布基础。随后进入阶段 7，把 UI 与核心照片同步体验重构到可被真实用户理解和愿意使用的程度。",
)

heading(doc, "14. 阶段 7 修订：UI、离线与同步体验", 1)
paragraph(doc, "阶段 7 的目标从“单纯 UI 爆改”修订为“产品体验重构”：既重做视觉风格，也补齐当前残缺入口和同步体验。")
table(
    doc,
    ["任务", "优先级", "开发要求", "验收标准"],
    [
        ["主 UI 重构", "P0", "移除明显占位；重构首页、地图相册、社群、我的页面的信息层级。", "30 秒内用户能理解：留迹是把照片变成可回看的生活地图；无死按钮、无空功能误导。"],
        ["照片同步设置页", "P0", "用户可选择同步范围，默认不主动同步隐私/隐藏相册；提供 Wi-Fi only 和同步状态。", "用户能看到同步进度、失败原因和待同步数量；可暂停/继续。"],
        ["重复照片治理", "P0", "结合 mediaId、拍摄时间、文件大小，后续补 photoHash；显示疑似重复而不是静默乱入。", "重复导入不会造成地图点位和统计显著膨胀。"],
        ["离线可用能力", "P1", "无网时仍可查看本地已导入照片、点位列表和待同步队列。", "断网打开 App 不白屏；可查看历史数据；新拍照片进入待同步。"],
        ["地图离线缓存评估", "P2", "调研高德 SDK 离线地图/缓存授权边界，不私自抓取瓦片长期存储。", "形成可行性结论：能做则进入后续阶段，不能做则用本地列表兜底。"],
        ["共同足迹原型", "P2", "设计共享地图、邀请好友、共同上传照片的最小原型。", "至少完成可点击原型或隐藏功能开关，不影响主流程。"],
        ["导出能力预留", "P2", "预留数据导出入口和后端能力规划。", "明确导出 JSON/CSV/图片包的字段与权限规则。"],
    ],
    widths=[1.4, 0.75, 2.6, 2.65],
)

heading(doc, "15. 阶段 11 修订：公测灰度发布规范", 1)
paragraph(
    doc,
    "灰度发布的本质是用可控的小风险替代不可控的全量风险。留迹涉及照片、位置、账号和社群数据，任何公测或核心功能更新都必须先灰度。",
)

table(
    doc,
    ["批次", "覆盖人群", "人数", "观察周期", "核心验证点"],
    [
        ["第 0 批", "内部团队 + 最信任种子用户", "20-50", "24 小时", "登录、同步、地图查看、发帖是否跑通；是否崩溃；是否数据错乱。"],
        ["第 1 批", "主动申请的活跃用户", "100-200", "48 小时", "不同机型/系统兼容性、同步性能、上传稳定性、反馈效率。"],
        ["第 2 批", "随机筛选的新注册用户", "500 左右", "72 小时", "新用户上手难度、留存、核心功能接受度、举报/反馈量。"],
        ["全量公测", "所有公测用户", "视规模", "持续监控", "指标稳定后扩大；每个后续小版本仍先灰度核心功能。"],
    ],
    widths=[0.9, 1.8, 0.8, 1.0, 3.0],
)

table(
    doc,
    ["灰度方式", "适用场景", "低成本实现", "注意事项"],
    [
        ["邀请码/白名单", "阶段 11 初始公测", "邀请码、用户表白名单、测试群分发", "最可控，适合早期；需要人工维护名单。"],
        ["用户标签灰度", "城市、人群、种子用户验证", "user.gray_tag / gray_level", "标签必须可解释，不能随机污染数据。"],
        ["功能开关灰度", "共同足迹、AI 回忆、云备份、付费入口", "feature_flags 配置表或后端配置文件", "比整包灰度更适合小团队。"],
        ["设备/网络灰度", "照片同步和上传性能验证", "按 Android 版本、机型、网络类型判断", "早期可先覆盖高配/Wi-Fi 用户，再扩展。"],
        ["应用市场灰度", "正式版上线", "小米/华为/OPPO 等市场分批发布", "适合上线后，但不如后端 feature flag 灵活。"],
    ],
    widths=[1.2, 1.65, 1.65, 2.9],
)

table(
    doc,
    ["类别", "放量条件", "回滚条件", "执行纪律"],
    [
        ["稳定性", "连续 24 小时崩溃率 < 0.5%。", "出现集中崩溃或启动失败。", "先停灰度，再定位，不在灰度中随手热改。"],
        ["接口", "核心接口错误率 < 1%。", "大面积登录失败、上传失败、同步失败。", "灰度日志必须带 gray=true、版本号和 requestId。"],
        ["数据", "无照片丢失、串号、错归属。", "出现 1 例确认的数据丢失或串号，立即回滚。", "涉及迁移前必须备份；只加字段，不破坏旧字段。"],
        ["用户反馈", "无高频致命反馈。", "同类严重问题重复出现。", "24 小时内给灰度用户反馈处理进展。"],
    ],
    widths=[1.0, 2.1, 2.0, 2.3],
)

callout(
    doc,
    "灰度红线",
    "不在周五下午或节假日前发布核心灰度；不灰度半成品；登录、同步、上传、支付、数据迁移类改动不得跳过灰度；回滚后不得删除灰度用户新产生的照片和核心数据，不兼容数据应隐藏或迁移。",
)

heading(doc, "16. 阶段 12 修订：增长、收费与长期壁垒", 1)
table(
    doc,
    ["方向", "建议做法", "启动前提", "验收标准"],
    [
        ["留存运营", "本周足迹报告、城市探索总结、那年今日。", "核心同步和地图体验稳定。", "推送打开率、报告分享率、次周回访提升。"],
        ["低成本裂变", "邀请好友注册并同步一定照片后，双方获得容量/徽章。", "云存储成本模型清楚。", "邀请转化率可量化，未诱导垃圾注册。"],
        ["城市探索徽章", "公园、博物馆、小众景点徽章。", "地点聚合和城市数据可用。", "能刺激分享，不影响主流程。"],
        ["AI 照片故事", "根据时间、地点、照片生成短文案。", "隐私告知和成本可控。", "用户愿意分享，且可一键关闭。"],
        ["付费灰度", "先免费给 100 名种子用户试用，再小范围真实支付。", "退款、订单、权益、客服流程具备。", "支付成功率、退款处理、权益到账全部可验。"],
        ["iOS 调研", "先调研 PhotoKit、定位、后台限制、跨平台成本。", "Android 市场验证数据正向。", "形成是否开发 iOS 原型的明确决策。"],
    ],
    widths=[1.25, 2.2, 2.0, 1.95],
)

heading(doc, "17. 数据库选型说明：为什么继续使用 PostgreSQL", 1)
paragraph(doc, "本轮讨论确认：项目继续使用 PostgreSQL，不切换 MySQL。原因不是 MySQL 不可用，而是 PostgreSQL 更适合留迹的长期形态。")
table(
    doc,
    ["维度", "PostgreSQL 优势", "对留迹的意义"],
    [
        ["位置与轨迹", "可接 PostGIS，空间查询生态成熟。", "后续附近照片、轨迹、地点聚合、城市探索更自然。"],
        ["复杂数据", "JSON、数组、约束、复杂查询能力强。", "照片元数据、AI 标签、用户行为、地点属性更容易演进。"],
        ["一致性", "事务和约束表达力强。", "账号、照片归属、点赞、评论、云同步更怕串号和不一致。"],
        ["成本", "免费开源，Docker/云端部署成本与 MySQL 接近。", "没有明显成本劣势，选更适合未来的。"],
        ["迁移风险", "现有后端、迁移脚本和云端部署已基于 PostgreSQL。", "现在切 MySQL 会增加不必要返工，收益不明显。"],
    ],
    widths=[1.25, 2.7, 3.0],
)

heading(doc, "18. 更新后的近期执行顺序", 1)
table(
    doc,
    ["顺序", "任务", "完成标志"],
    [
        ["1", "执行阶段 6.5：安全、合规、错误码、Token 轮换、日志审计、上传校验、迁移回滚纪律。", "阶段 6.5 验收表通过并 Git 存档。"],
        ["2", "梳理开源协议清单、域名/应用名预留、证据链规范。", "形成 THIRD_PARTY/NOTICE 草案和证据链文件夹规范。"],
        ["3", "进入阶段 7：UI 与照片同步体验重构。", "同步设置、离线兜底、无占位主界面可被真实用户试用。"],
        ["4", "建立灰度基础：gray_level、gray_tag、feature_flags、版本号和日志标记。", "后端能按用户开启/关闭功能，日志可区分灰度版本。"],
        ["5", "阶段 10-11 进行市场验证与公测灰度。", "按种子用户标准招募，按批次放量，有明确全量/回滚条件。"],
    ],
    widths=[0.75, 4.2, 2.3],
)

doc.save(OUT)
print(OUT)
