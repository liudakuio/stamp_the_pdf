# PDF 盖章工作台

一个无需数据库、无需完整若依框架的 Spring Boot 小项目：上传 PDF 与印章，在浏览器里拖拽定位，导出盖章后的 PDF。界面采用仿若依后台风格（顶部导航 + 左侧菜单 + 内容区），业务代码复用自需求材料中提供的 `com.ruoyi.pdfseal` 模块。

## 功能

- 上传待盖章 PDF（≤ 20MB），读取页数与每页尺寸；支持一次选择多个 PDF（最多 20 个）。
- PDF 单页 PNG 预览（130 DPI），支持上一页/下一页。
- 上传 PNG / JPG / PDF 印章，自动转透明底并生成预览。
- 拖拽印章定位，调整大小、透明度、旋转角度，一键重置。
- 「添加盖章」把当前页位置加入列表，支持跨页与同页多处，可逐条删除或一键清空。
- 预览当前页显示已添加盖章的编号标记；导出时一次盖完所有位置，生成 `盖章文件.pdf`。
- 多文件模式按统一单据类型逐个固定盖章，打包为 `盖章文件.zip`；ZIP 内保持上传原名，失败项自动跳过并记录到 `失败清单.txt`。
- 空文件、超 20MB、格式不符、页码越界、token 过期均有明确提示。

## 技术栈

| 层 | 选型 |
| --- | --- |
| 运行时 | JDK 8（本机 `D:\app\jdk8`） |
| 框架 | Spring Boot 2.7.18 + Spring MVC + Thymeleaf |
| PDF | Apache PDFBox 2.0.30（仅核心依赖） |
| 前端 | 原生 HTML / CSS / JavaScript，无前端框架 |
| 构建 | Maven 3.9.16 |
| 存储 | 本地临时目录 + 内存索引，无数据库、无 Redis |

## 目录结构

```text
.
├── pom.xml                         # Maven 单模块配置
├── src/main/java/com/ruoyi/
│   ├── PdfsealApplication.java     # 启动入口
│   ├── web/HomeController.java     # 仿若依首页
│   ├── common/core/domain/AjaxResult.java
│   └── pdfseal/                    # 上传、预览、盖章、暂存、图片处理
│       ├── controller/             # PdfSealController（HTTP 入口）
│       ├── service/                # PdfSealService 接口 + impl/ 实现
│       ├── domain/                 # PdfInfo / SealPosition
│       ├── support/                # PdfTokenStore（临时文件暂存）
│       └── util/                   # SealImageProcessor（图片处理）
├── src/main/resources/
│   ├── application.properties
│   ├── templates/index.html        # 后台框架页
│   ├── templates/pdfseal/seal.html # 盖章操作页
│   ├── static/css/                 # app.css / seal.css
│   ├── static/js/app.js
│   └── static/pdfseal/
│       ├── stamp-presets.js         # 固定盖章预设（横版/竖版/通知）
│       └── seal.js                  # 盖章页面交互逻辑
├── src/test/java/...               # 服务层、ZIP 接口与响应对象测试、样例素材生成器
├── sql/pdfseal_menu.sql            # 若依菜单 SQL，仅作参考，本项目不执行
└── examples/                       # 材料中的效果示例图
```

## 构建

在 PowerShell 中执行（JDK8 环境下必须显式切换 wagon 传输，且 `-D` 参数要整体加引号）：

```powershell
$env:JAVA_HOME='D:\app\jdk8'
& 'D:\app\Maven\apache-maven-3.9.16\bin\mvn.cmd' "-Dmaven.resolver.transport=wagon" -B clean package
```

首次构建会从阿里云镜像下载 PDFBox 等依赖；后续构建可直接复用本地仓库。

## 启动与访问

```powershell
& 'D:\app\jdk8\bin\java.exe' -jar target\pdfseal-light-1.0.0.jar
```

浏览器打开 <http://localhost:9990>，点击左侧菜单「PDF 盖章」（端口由 `application.properties` 的 `server.port` 决定）。

如需换端口：`java -Dserver.port=8081 -jar target\pdfseal-light-1.0.0.jar`。

## 使用流程

### 单文件固定位置盖章（推荐）

1. 点击「上传 PDF」选择待盖章文件（支持多页）。
2. 点击「上传印章」选择 PNG / JPG / PDF 印章。
3. 选择单据类型：「货物报关单」或「口岸检查通知」。
4. 点击「按单据类型固定盖章」，系统按预设位置生成盖章：货物报关单跳过最后一页，其余页各盖一处；口岸检查通知按实际页数盖章。
5. 点击「导出盖章 PDF」，一次生成全部盖章后的文件。

### 多文件批量盖章（ZIP）

1. 勾选「多文件批量盖章（ZIP）」，选择多个待盖章 PDF（最多 20 个）。
2. 点击「上传印章」选择 PNG / JPG / PDF 印章。
3. 在单据类型中选择统一类型：货物报关单或口岸检查通知。
4. 页面逐个上传 PDF，并在批量清单中显示就绪/失败状态。
5. 点击「批量盖章并下载 ZIP」，系统对每个 PDF 分别套用固定预设，导出 `盖章文件.zip`。
6. ZIP 内每个盖章后 PDF 保持上传时的文件名；重名自动加 `(2)` 等序号；失败项写入 `失败清单.txt`。

批量模式只使用固定位置，不提供拖拽微调；需要手动定位时请取消勾选并使用单文件模式。

### 手动拖拽盖章

1. 上传 PDF 与印章后，在预览图上拖动印章，用右侧滑块调整大小、透明度和角度。
2. 点击「添加盖章」，当前位置加入右侧列表，并在预览上显示编号标记。
3. 用「‹ / ›」翻到其他页，重复添加；同一页也可以添加多处。
4. 列表项可单条「删除」，或点「清空盖章」重来。
5. 点击「导出盖章 PDF」，一次性生成包含所有盖章的 PDF。

两种方式可以混用：先一键固定盖章，再手动补充其他位置。重新上传 PDF 或印章会清空盖章列表，避免旧记录误用。

## 固定盖章预设

| 单据类型 | 页面方向 | 预设位置 |
| --- | --- | --- |
| 货物报关单 | 横版（如 `/Rotate 90` 的页面） | 页面下方中部 |
| 货物报关单 | 竖版 | 页面下方偏右 |
| 口岸检查通知 | 竖版 | 页面底部偏右 |

货物报关单的最后一页不盖章；只有一页的报关单不会生成固定盖章，可改用手动拖拽添加。

预设以页面宽高比例描述（`static/pdfseal/stamp-presets.js`），按每页 `/Rotate` 角度换算成 PDF 坐标，因此横版报关单即使 MediaBox 是竖版也能盖到正确位置。切换单据类型不会自动盖章；再次点击固定盖章会替换已有固定结果，避免重复盖章。

## HTTP 接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/` | 仿若依首页 |
| GET | `/pdfseal/seal` | 盖章操作页 |
| POST | `/pdfseal/uploadPdf` | 上传 PDF，返回 `token` 与每页尺寸 |
| POST | `/pdfseal/uploadSeal` | 上传印章，返回透明 PNG dataURL |
| GET | `/pdfseal/preview?token=&page=&dpi=` | 单页 PNG 预览流 |
| POST | `/pdfseal/stamp` | 单页盖章（保留旧调用兼容） |
| POST | `/pdfseal/stampBatch` | 单文件多位置盖章：`token`、`sealFile`、`positions`（JSON 数组） |
| POST | `/pdfseal/stampZip` | 批量盖章打包：`tokens`/`names`/`positions` 均为 JSON 数组字符串、`sealFile`；返回 ZIP |

## 验证

构建时已包含 11 个单元测试：

- PDF 页数与尺寸读取、PNG 预览字节、单页盖章 PDF 有效性与图片 XObject。
- 三页 PDF 批量盖章：第 1 页两处、第 2 页一处、第 3 页零处的分布断言。
- 页码越界、空位置列表、非法印章格式三条异常路径。
- `AjaxResult.success(String)` 字符串数据不被误判为消息的回归用例。
- `/pdfseal/stampZip`：ZIP 响应头、中文原名保留、重名序号、失败 token 跳过并写入 `失败清单.txt`。

`mvn test` 会在 `target/verify/` 生成 `sample.pdf`、`sample-3pages.pdf`、`sample-seal.png`、`stamped.pdf`、`stamped-batch.pdf`，可直接用于页面上传测试。

本次实际验证结果：

- `mvn "-Dmaven.resolver.transport=wagon" -B clean package`：`BUILD SUCCESS`，`Tests run: 11, Failures: 0, Errors: 0`。
- 应用启动：Tomcat 8080，无错误日志。
- HTTP 冒烟：上传三页合同返回 `pages=3`；`/pdfseal/stampBatch` 返回 200 `application/pdf` 且以 `%PDF-` 开头；空位置列表返回 500 中文提示。
- 浏览器验证：上传三页 PDF 与印章 → 第 1 页添加盖章 → 翻到第 2 页再添加 → 删除一条后重新添加 → 导出下载 `盖章文件.pdf`；列表计数、标记、清空和导出禁用态均符合预期。截图见 `target/verify/browser-multi-page.png`。

## 说明与限制

- 本项目**不连接数据库**。`sql/pdfseal_menu.sql` 来自若依单体版材料，仅在实际接入若依时参考。
- 上传的 PDF 暂存在系统临时目录 `ruoyi-pdfseal`，token 默认 2 小时过期，下次上传时顺带清理过期文件。
- 未提供登录鉴权，定位为本地演示工具，**请勿直接暴露公网**。
- 印章按 300 DPI 处理，超大印章图片会占用较多内存。
- 单次盖章最多 100 处（按每个 PDF 计），超出时需分批操作；同一页允许添加多处。
- 批量模式一次最多 20 个 PDF，每个 PDF 仍不超过 20MB；`spring.servlet.multipart.max-request-size=200MB`，部署时 Nginx `client_max_body_size` 需同步放大到 200m 以上。
- 批量模式每个 PDF 的 token 独立计数，均按 2 小时过期；失败文件不进入 ZIP，页面与 `失败清单.txt` 会列出原因。
- CSS 中按规范引入了 Tailwind CDN，仅作为样式增强；离线环境下本地 CSS 已完整定义所有样式，不影响使用。
