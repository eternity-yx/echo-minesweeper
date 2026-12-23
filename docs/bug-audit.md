# Echo Minesweeper 阶段性项目复核与修复记录

## 一、复核范围与方法

本轮对阶段性项目（选项一：控制台扫雷）的模型、核心规则、随机布雷、输入解析、终端字符集与完整控制台流程进行只读审计和动态验证。除原有 78 个测试外，重点检查了正常路径难以覆盖的边界：任意 `long` 时钟值、Unicode 空格、公开注入点和跨 JDK 控制台行为。

确认并修复 **4 项问题**，自动化测试由 **78 增至 87**。

---

## 二、已确认并修复的问题

### B01 · 中 · 负的 `nanoTime()` 被错误当作“计时未开始/未结束”

- **位置**：`MinesweeperGame.startedAtNanos`/`finishedAtNanos` 及 `getElapsedSeconds/open`。
- **原因**：用 `-1L` 和 `< 0`/`>= 0` 表示未设置状态，但 Java SE 规范明确规定 `System.nanoTime()` 的起点任意、返回值可以是负数；公开构造器还允许注入任意 `LongSupplier`。
- **触发与旧行为**：`AtomicLong clock = new AtomicLong(-5_000_000_000L)`，首次翻开后到 `-3_000_000_000L`，实际 `getElapsedSeconds()` 仍为 `0`；因为此后 `startedAtNanos < 0` 仍成立，每次合法翻开都会重设起点。若在负时刻输掉，`finishedAtNanos` 为负，终局判断 `finishedAtNanos >= 0` 为假，停止后的计时仍会继续增长。
- **修复**：改用独立的 `boolean timerStarted`、`boolean timerFinished` 保存生命周期状态；纳秒值仅做差值 `Math.max(0L, end - start)`，不再占用 `-1` 作为哨兵。
- **回归测试**：`MinesweeperGameTest.timerWorksAcrossNegativeNanotimeValuesAndStillFreezesAtLoss`。从 `-5s` 首次翻开，到 `-3s` 应为 `2s`；再次合法翻开并推进到 `-2s` 应为 `3s`（验证不会重设基线）；负时刻踩雷后再把时钟拨到 `+1s`，经过时间仍冻结在 `3s`。

### B02 · 高 · 仅含 NBSP 等 Unicode 空格的输入导致 `ArrayIndexOutOfBoundsException`

- **位置**：`CommandParser.parse` 的 `rawInput.strip()` 与 `split("[\\s\\p{Z}]+")`。
- **原因**：`String.strip()`/`Character.isWhitespace` 不把 `U+00A0` NBSP、`U+2007`、`U+202F` 当作空白；但分词正则 `\p{Z}` 把它们当分隔符。输入仅由一个 NBSP 构成时，`strip()` 后仍非空，随后 `split` 得到长度 0 的数组，`tokens[0]` 直接越界。前导 NBSP 配合法指令时还会得到空的首 token，误报“无法识别指令”。
- **动态复现（修复前）**：在控制台选择初级后输入一行仅含 `\u00A0`（或 `\u2007`、`\u202F`），旧程序打印 `Exception in thread "main" java.lang.ArrayIndexOutOfBoundsException: Index 0 out of bounds for length 0` 并以状态 1 崩溃，违反“任何无效输入不得产生未处理运行时异常”的及格基准。
- **修复**：
  - 新增 `util.TextNormalizer`，按 `Character.isWhitespace || Character.isSpaceChar` 去除首尾全部 Unicode 空白/空格；
  - `CommandParser` 使用它获得与分词规则一致的定义，并保留防御性空 tokens 检查；
  - `ConsoleApplication` 的难度选择也统一使用该规范化，因此 NBSP 包裹的 `1` 可正常选难度，纯 NBSP 行提示无效而不崩溃。
- **回归测试**：`CommandParserTest` 新增 6 个参数化/契约用例（仅 NBSP/U+2007/U+202F/混合空白都友好失败；NBSP 作为首尾或内部分隔符可解析 open/flag）；`ConsoleApplicationTest.invalidInputsAreHandledFriendly...` 脚本加入菜单与对局中的 NBSP 行、NBSP 包裹的难度编号，断言全程友好反馈并正常退出。

### B03 · 低 · 注入布雷策略只校验了首击格本身，未校验八邻域

- **位置**：`MinesweeperGame.open` 的 `mines.contains(coordinate)` 检查；`MinePlacer` 接口文档只写了数量/范围。
- **原因**：对外承诺“首击格及八邻域一定无雷、必定触发空白级联”，公开四参构造器也允许外部注入 `MinePlacer`，但服务层只拦住了首击坐标本身是雷的情况。若注入布局在首击相邻格放雷，首击会翻开数字格而不级联，违反同一服务层的不变量。内置 `RandomMinePlacer` 正确排除九宫格，因此仅影响注入/扩展路径。
- **修复**：`MinePlacer` 接口 Javadoc 明确九宫格契约；`MinesweeperGame` 在 `Board.placeMines` 前用 `violatesFirstClickProtection` 检查整张注入雷区与首击的切比雪夫距离，任意一雷在九宫格内即抛 `IllegalStateException`。校验在落盘、启动计时之前完成，因此拒绝后棋盘仍 COVERED、未布雷、IN_PROGRESS、计时 0。
- **回归测试**：`MinesweeperGameTest.injectedMinePlacerMustRespectWholeFirstClickProtectionZone` 对八个相邻方向逐一注入非法布局并验证异常类型、提示、零副作用；既有正常固定布局与随机策略测试继续通过。

### B04 · 中（跨 JDK 兼容）· JDK 22–24 重定向 I/O 时误用 Console 字符集

- **位置**：`Main.main` 的 `System.console() != null ? console.charset() : Charset.defaultCharset()`。
- **原因**：JDK 22 起 JLine 为默认 Console provider，`System.console()` 即使在 stdin/stdout 被重定向时也可能非 null，必须用 JDK 22 新增的 `Console.isTerminal()` 判断。误把非 null 当交互终端会选择 native 编码，使重定向输出按系统 ANSI 代码页（如 Cp1252/GBK）而不是默认 UTF-8 编码，中文可能变成 `?` 或非预期编码。JDK 25+ 默认 provider 恢复重定向返回 null，但显式 JLine provider 仍可能受影响。
- **本地条件说明**：本机只安装 JDK 21，无法直接执行 JDK 22–24 分支；依据 Java API 变更做跨版本修复。JDK 21 上重定向 `--help` 已验证输出合法 UTF-8。
- **修复**：`Main.selectCharset(Console)` 在 console 非 null 时通过反射调用 `Console.isTerminal()`（项目以 Java 17 编译，不能直接引用 JDK 22 才有的方法）；只有真实终端才用 `console.charset()`，重定向使用 `Charset.defaultCharset()`。JDK 17–21 不存在 `isTerminal()` 时沿用历史判断。参数错误信息也改用选定字符集，避免重定向 stderr 时仍混用编码。
- **回归测试**：`MainTest.nullConsoleUsesDefaultCharsetForRedirectedIo` 验证无 Console 分支；真实交互/重定向路径使用打包 JAR 在黑盒验收中回归。

---

## 三、复核过但未修改的边界

- `InputReader.readLine()` 把底层 `IOException` 与 EOF 都映射为空 `Optional`，应用统一提示“输入已结束”并优雅退出；不会崩溃或泄漏，属于现有文档约定。
- `NO_COLOR` 非空时优先级高于 `--color`，与 README 的回退说明一致，不视为缺陷。
- 三轮难度、首击延迟布雷、BFS 跳过旗帜并在数字边缘停止、错误旗 `x`、踩雷揭示全部雷位、胜利补旗、极值坐标、EOF 与禁用 ANSI 等既有核心逻辑复核无新增缺陷。

## 四、验证摘要

- `mvn clean package`：**87 个测试全部通过**，0 failures / 0 errors / 0 skipped；仍为单模块、无第三方运行时依赖，生成可执行 JAR。
- 修复后真实打包 JAR 控制台脚本验证：菜单/对局输入 NBSP 不崩溃并继续接受正常指令、最终正常退出；`--no-color` 不输出转义序列。
- 从 Git 已跟踪文件导出的干净源码重新构建验证，防息屏保护在全部工作完成后释放。
