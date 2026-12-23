# 回声实验室 · Echo Minesweeper

> 回声实验室 2026 年 Java 方向招新阶段性考核 · 选项一：控制台扫雷游戏（Minesweeper）

一个纯 Java 实现、无第三方运行时依赖的控制台扫雷项目。它完整实现了任务书列出的基础需求，并完成了终端 ANSI 颜色、耗时计时、自定义难度三项加分项。

项目不只追求“能玩”：业务规则、控制台输入输出、指令解析与程序装配各自独立成层；每一步状态变更都受封装约束，并配有 JUnit 5 自动化测试。

## 完成情况

| 考核点 | 实现 |
| --- | --- |
| 网格与地雷模型 | 初级 `9 × 9 / 10 雷`、中级 `16 × 16 / 40 雷`、高级 `16 × 30 / 99 雷`；`COVERED`、`REVEALED`、`FLAGGED` 三种状态互斥 |
| 坐标系统 | 行从上到下、列从左到右，均为 `1` 起始；棋盘带有行号与列标 |
| 首步安全保底 | 首次**合法**翻开后才动态布雷，首击格及其八邻域全部排除，首击必为空白格 |
| 交互指令 | `open/o` 翻开、`flag/f` 插旗与取消；重复翻开、已翻开格插旗、直接翻开插旗格均被拦截并提示 |
| 空白级联 | 使用 `ArrayDeque` + BFS 自动展开连通空白区，到数字格边缘停止；不会误翻旗帜格 |
| 胜负结算 | 踩雷即负并揭开全部雷位；所有非雷格翻开即胜并为剩余地雷自动补旗；结束后拒绝继续落子 |
| 健壮输入 | 空行、非数字、小数、超出 `int` 的数值、越界、负数、缺参、多参、未知指令、EOF 均有友好反馈，程序不崩溃 |
| 工程结构 | 按 `app / model / service / view / util` 分包；`main` 只负责装配；JUnit 5 测试覆盖模型、引擎、解析、渲染和完整控制台流程 |
| 加分项 | ANSI 数字配色与清屏、开始至结束的秒级计时、三档自定义难度 |
| Git 交付 | 公开仓库；合规 `.gitignore`；按功能演进的多次 Commit；完整 Markdown 说明 |

## 环境与快速开始

### 环境要求

- JDK 17 或更高版本（本项目在 JDK 21.0.12 上验证，编译目标为 Java 17）
- Maven 3.9 或更高版本（本项目在 Maven 3.9.16 上验证）
- 支持中文与 ANSI 的终端，例如 Windows Terminal、PowerShell 7、Linux/macOS 常见终端

### 编译、测试与运行

在项目根目录依次执行：

```bash
mvn clean test
mvn clean package
java -jar target/echo-minesweeper-1.0.0.jar
```

`mvn clean package` 会自动执行全部测试，并生成包含 `Main-Class` 清单的可执行 JAR。无需手动设置 classpath。

也可以通过 Maven 直接运行已编译的类：

```bash
mvn -q compile exec:java
```

### 启动选项

```text
java -jar target/echo-minesweeper-1.0.0.jar [选项]
  --no-color   关闭 ANSI 数字颜色与清屏
  --color      启用 ANSI 颜色与清屏（默认）
  --help, -h   显示帮助
```

默认使用 ANSI 亮色显示数字并清屏重绘。若不支持 ANSI、需要保存纯文本日志，或终端颜色异常，可使用 `--no-color`；也可以设置非空环境变量 `NO_COLOR`（PowerShell：`$env:NO_COLOR="1"`）。

## 游戏指南

### 难度选择

启动后输入编号并回车：

| 编号 | 难度 | 棋盘 | 地雷 |
| --- | --- | --- | --- |
| `1` | 初级 | `9 × 9` | 10 |
| `2` | 中级 | `16 × 16` | 40 |
| `3` | 高级 | `16 × 30` | 99 |

菜单中可输入 `q`、`quit` 或 `exit` 退出；无效编号可重新输入。

### 对局指令

| 指令 | 简写 | 作用 |
| --- | --- | --- |
| `open <行> <列>` | `o <行> <列>` | 翻开指定格，例如 `open 3 4` |
| `flag <行> <列>` | `f <行> <列>` | 插旗；对已插旗的未翻开格再次执行则取消旗帜 |
| `help` | `h` 或 `?` | 查看指令帮助 |
| `restart` | `r` | 放弃当前局，立刻以当前难度开始新局 |
| `menu` | `m` | 返回难度选择菜单 |
| `quit` | `q` | 退出游戏 |

补充说明：

- 指令关键字不区分大小写，行、列之间支持普通空白；行列必须为整数。
- 首次**有效**的 `open` 才会布雷并启动计时；插旗、非法指令、越界坐标、被锁定格的无效操作都不会布雷或启动计时。
- 首次翻开前允许先行插旗。第一次翻开后，首击格及八邻域不含雷，因此一定触发空白级联。
- 已插旗格在取消旗帜前不可翻开；已翻开格不可再次翻开或插旗。
- 胜利或失败后棋盘定格，只接受 `r` 再来一局、`m` 更换难度、`q` 退出（仍可查看 `help`）。

### 图例与界面

```text
      1  2  3  4  5  6  7  8  9
    +---------------------------+
  1 | #  #  #  #  #  #  #  #  # |
  2 | #  #  #  #  #  #  #  #  # |
  3 | #  #  #  #  #  #  #  #  # |
  ...
    +---------------------------+
图例：# 未翻开   . 空白   F 旗帜   * 地雷   x 错误旗帜
```

| 符号 | 含义 |
| --- | --- |
| `#` | 未翻开（`COVERED`） |
| `.` | 已翻开的空白格，相邻雷数为 0 |
| `1`–`8` | 已翻开的安全格及其相邻雷数 |
| `F` | 已插旗（`FLAGGED`） |
| `*` | 失败结算时揭开的实际雷位 |
| `x` | 失败结算时插在安全格上的错误旗帜 |

棋盘每格固定占 3 个显示列，含左右边界竖线；行号右对齐。状态栏动态显示当前难度、插旗数量与耗时。数字使用 ANSI 亮色：1 蓝、2 绿、3 红、4 品红、5 黄、6 青、7 白、8 灰。

## 系统架构

项目采用分层、低耦合的面向对象结构。依赖方向为“入口 → 应用编排 → 领域/视图”，领域层不依赖输入输出。

```text
Main
 └─ app.ConsoleApplication ──→ view.InputReader / CommandParser
        │                    └→ view.ConsoleView ─→ view.BoardRenderer
        ├─ service.MinesweeperGame ─→ model.Board ─→ model.Cell / CellState / Coordinate
        │        ├─ service.RandomMinePlacer（实现 MinePlacer）
        │        ├─ model.Difficulty / GameStatus
        │        └─ service.MoveResult
        └─ app.LaunchOptions
util.Ansi（无状态转义序列常量）、util.TextNormalizer（Unicode 空白规范化）
```

### 包与主要类职责

| 包 / 类 | 职责 |
| --- | --- |
| `Main` | 唯一的程序入口：解析启动选项、适配终端字符集（通过 `Console.isTerminal()` 兼容 JDK 22–24 重定向场景）、装配输入输出/随机数/时钟，然后启动应用。不含游戏规则 |
| `app.ConsoleApplication` | 用例编排：难度菜单、对局循环、指令分派、重开/换难度/退出，将游戏结果交给视图。通过工厂与构造器注入依赖以便集成测试 |
| `app.LaunchOptions` | 解析 `--no-color`、`--color`、`--help` 等启动参数并给出用法 |
| `model.Board` | 聚合根。持有网格，封装一次性布雷、相邻雷计数、BFS 级联翻开、插旗切换、终局揭示/补旗、安全格统计，保证状态不变量 |
| `model.Cell` | 单个格子的状态、雷标记与相邻雷数。变更方法均为包级私有，只能由同包的 `Board` 受控调用 |
| `model.CellState` | 互斥的三态枚举：未翻开 / 已翻开 / 已插旗 |
| `model.Coordinate` | 不可变零基坐标值对象，与外部一基坐标隔离 |
| `model.Difficulty` / `GameStatus` | 难度规格枚举；`IN_PROGRESS / WON / LOST` 对局状态 |
| `service.MinesweeperGame` | 一局游戏的核心业务：校验动作、首次有效翻开后延迟布雷并校验完整首击保护圈、胜负结算、不受时钟正负影响的计时与结束后锁局 |
| `service.MinePlacer` / `RandomMinePlacer` | 布雷策略抽象与随机实现；契约要求首击九宫格无雷，固定雷区可在测试中注入（服务层同样校验该不变量） |
| `service.MoveResult` | 一次操作的结果值对象：是否生效 + 反馈文本；被拒绝的动作不改变状态 |
| `view.InputReader` | 基于 `BufferedReader` 的逐行读取，EOF 或读取失败返回空 `Optional`，让应用优雅退出 |
| `view.CommandParser` / `Command` / `CommandType` / `ParseResult` | 把原始文本解析为不可变指令；精确校验参数个数与整数格式，把语法错误转为友好失败结果而不是向外抛异常 |
| `view.BoardRenderer` | 纯渲染器：把棋盘状态转换为定宽对齐的文本行；处理颜色与胜负符号，不修改模型 |
| `view.ConsoleView` | 统一管理欢迎页、菜单、棋盘、状态栏、帮助、提示语、清屏与退出语 |
| `util.Ansi` | ANSI SGR/清屏转义序列常量及按开关包装文本的纯函数；没有全局可变状态 |
| `util.TextNormalizer` | 统一按 `isWhitespace || isSpaceChar` 去除首尾 Unicode 空白，覆盖 NBSP/U+2007/U+202F 等空格字符 |

### 关键设计

1. **三态由枚举与封装守卫。** 没有用多个可能互相矛盾的布尔值表示格子；`Cell` 的状态写入受控于 `Board`，避免视图或其他服务绕过规则。
2. **延迟布雷 + 首击保护圈。** `MinesweeperGame.open` 只有在坐标合法、格子未插旗且未翻开时才调用布雷策略，因此“首次有效输入后再布雷”是结构上的保证，而不依赖回滚。
3. **BFS 而非递归。** 级联使用显式队列逐层展开：翻开起点；若起点相邻雷数为 0，弹出空白格、翻开并检查其八邻域；只把相邻雷数同样为 0 的新格入队。数字格在边缘被翻开但不再扩散，因此不会栈溢出，也不会越过数字边界。
4. **胜负与终局表现。** 翻到雷时记录 `LOST`、停止计时、揭示所有雷位（含曾被误插旗的雷）；安全格全部翻开时记录 `WON`、停止计时、自动为剩余地雷补旗。无论哪种结局，服务层随后拒绝改变棋局的 `open/flag`。
5. **可测试性来自依赖注入。** `LongSupplier` 单调时钟替代直接读系统时间；`MinePlacer` 可注入固定雷区；`ConsoleApplication` 可注入游戏工厂与字符串输入输出，因此能稳定测试胜利、失败、重开与 EOF 等完整流程。

## 输入健壮性

输入处理是一条有边界的流水线：`InputReader → CommandParser → MinesweeperGame`。

- **按行读取**：不用 `Scanner.nextInt()` 直接消费混合文本，空白行不会让输入位置错位。
- **语法层**：识别关键字与简写、忽略大小写和多余空白；首尾及分隔均覆盖 NBSP 等 Unicode 空格（仅含 NBSP 的行也安全提示重输，不会数组越界）；缺参/多参给出正确格式；`Integer.parseInt` 的 `NumberFormatException` 被捕获，字母、小数、符号、超长整数都不会逃逸。
- **领域层**：解析出的整数可能仍是 `Integer.MIN_VALUE`、`MAX_VALUE`、`0` 或负数；服务层用不会溢出的比较校验一基行列范围，并返回 `MoveResult.rejected(...)`。
- **状态层**：插旗格、已翻开格、终局后的操作均给出准确原因；被拒绝的操作不布雷、不翻格、不改变计时。
- **输入结束**：EOF 不抛 `NoSuchElementException` 或 `NullPointerException`，而是提示并正常退出。

## 自动化测试

执行：

```bash
mvn clean test
```

共有 **87** 个 JUnit 5 测试用例，使用 JUnit Jupiter `5.11.4`（唯一依赖，作用域为 `test`）：

| 测试类 | 关注点 |
| --- | --- |
| `BoardTest`（9） | 初始状态、参数校验、相邻雷计数（含边界）、级联边界与旗帜跳过、三态转换、失败揭示与胜利补旗 |
| `RandomMinePlacerTest`（3） | 多个随机种子下雷数正确、首击九宫格无雷、角点裁剪、非法参数 |
| `MinesweeperGameTest`（9） | 60 个随机种子首击安全、首次有效操作才布雷、延迟计时、旗标规则、踩雷锁局、整局翻完获胜、时间冻结、极值坐标；新增负纳秒时钟计时/冻结、注入布雷器违反首击九宫格的拒绝与零副作用 |
| `CommandParserTest`（51） | 指令与别名、大小写、Unicode 空白、45 组格式/数值异常输入不抛异常、错误信息可操作；新增 NBSP/U+2007/U+202F 仅空白行与首尾/内部分隔 |
| `BoardRendererTest`（5） | 三档宽度对齐（含 30 列高级棋盘）、ANSI 配色、失败后地雷/错旗符号、1–8 数字颜色分类 |
| `LaunchOptionsTest`（3） | 默认颜色、启动开关优先级、未知参数 |
| `ConsoleApplicationTest`（6） | 通过脚本化 stdin/stdout 验证非法输入循环（含 NBSP 行及 NBSP 包裹难度）、真实控制台输入通关、失败后锁局、再来一局、返回菜单、EOF、颜色开关 |
| `MainTest`（1） | 无交互 Console 时选择默认字符集，保护重定向输出 |

测试对时间使用可控 `AtomicLong`，对随机与雷区使用固定种子/固定布局，不存在依赖真实耗时或“碰巧随机到好局”的不稳定断言。

## 项目结构

```text
echo-minesweeper/
├─ .gitignore
├─ pom.xml
├─ README.md
├─ docs/
│  └─ bug-audit.md                 阶段性项目复核与修复记录
└─ src/
   ├─ main/java/com/echolab/minesweeper/
   │  ├─ Main.java
   │  ├─ app/       ConsoleApplication, LaunchOptions
   │  ├─ model/     Board, Cell, CellState, Coordinate, Difficulty, GameStatus
   │  ├─ service/   MinesweeperGame, MinePlacer, RandomMinePlacer, MoveResult
   │  ├─ util/      Ansi, TextNormalizer
   │  └─ view/      BoardRenderer, Command, CommandParser, CommandType,
   │                ConsoleView, InputReader, ParseResult
   └─ test/java/com/echolab/minesweeper/
      ├─ MainTest.java
      ├─ app/       ConsoleApplicationTest, LaunchOptionsTest
      ├─ model/     BoardTest
      ├─ service/   MinesweeperGameTest, RandomMinePlacerTest
      └─ view/      BoardRendererTest, CommandParserTest
```

根目录 `.gitignore` 忽略 `target/`、`out/`、`bin/`、`*.class`、`*.jar` 等编译产物，以及 `.idea/`、`.vscode/`、`*.iml`、Eclipse 配置等 IDE 文件；仓库只跟踪源码、配置与文档。

## 遇到的困难与解决体会

### 1. 首击安全如何与级联稳定配合

一开始容易把“先生成雷再检查首击”写成补丁式重抽：既要处理边界，又可能让第一格虽然安全却紧邻数字，级联体验不稳定。我把布雷改为首次有效 `open` 后的延迟步骤，并把候选格限制在首击格及其八邻域之外；边界处保护圈自然裁剪，同时检查剩余候选是否足够。这样首击必定安全且为空白格，随机性仍只存在于合法候选集合内。体会是：把时序写进职责边界，比事后修补不变量更可靠。

### 2. 旗帜与自动展开的边界

三种状态中“已插旗”并不是“未翻开”的同义词。如果 BFS 把旗帜格当作普通未翻开格自动打开，玩家的标记就会失去意义；反之，插旗格又必须能被再次 `flag` 取消。最终由 `Cell` 的私有化状态转换和 `Board` 的规则守卫统一处理：级联只处理 `COVERED` 格，旗帜格保留；已翻开格既不能插旗也不能重复翻开。三态枚举比多个布尔组合更不容易产生非法状态。

### 3. 非法输入不是异常路径，而是正常业务分支

直接使用 `Scanner.nextInt()` 或让 `NumberFormatException` 冒泡，会把一次打错字变成程序崩溃；而先转成 `row - 1` 再判断还可能遇到极值溢出。我的做法是按行读取后由 `CommandParser` 全量验证参数个数并捕获整数解析异常，再由 `MinesweeperGame` 对原始一基整数做范围比较，最后才构造零基 `Coordinate`。语法错误用 `ParseResult`、规则拒绝用 `MoveResult` 表达，应用循环无需靠捕获运行时异常维持运行。这让我体会到：可预期的用户错误应设计成返回值，而不是用异常做正常流程控制。

### 4. 让计时与终局可重复验证

真实耗时会让自动化测试变慢且不稳定。我把时钟抽象为 `LongSupplier`：生产环境传 `System::nanoTime`，测试传可手动推进的假时钟。首次合法翻开时记录起点，胜/负瞬间记录终点，之后 `getElapsedSeconds()` 不再变化；插旗或无效输入不会偷跑计时。同理，抽象 `MinePlacer` 后可以用固定雷区确定性地覆盖通关与踩雷分支。适当的依赖注入并非过度设计，而是让核心规则可以被精确验证。

### 5. ANSI、对齐与 Windows 控制台字符集

颜色码本身也占字符数，如果先拼好带转义序列的整行再补齐宽度，终端里的棋盘会错位。我的实现先为每个格子生成固定宽度的可见符号，再单独包裹颜色，因此原始字符串长度不同，终端显示宽度仍一致。另一个实际问题是 Windows 控制台的本地编码可能不是 UTF-8：入口优先采用交互控制台的字符集，重定向时使用默认字符集，并提供 `--no-color` / `NO_COLOR` 作为纯文本回退。体会是视图细节不应渗入模型，否则配色需求很容易破坏核心代码的可读性。

### 6. 用渐进式提交记录真实演进

开发过程按“工程骨架 → 数据模型 → 核心引擎 → 解析与渲染 → 应用编排 → 兼容性修复 → 文档”推进，每次提交只聚焦一个意图，且在各阶段运行相应测试。分阶段提交不仅满足考核要求，也让我在定位失败时能快速判断问题属于模型、规则还是交互层。最终提交历史本身就是一份可读的设计过程记录。

### 7. 复核补记：边界值也会击穿“看似合理”的假设

后续复核发现三个容易被正常路径掩盖的问题：用负数当计时哨兵与规范允许为负的 `nanoTime()` 冲突；`String.strip()` 与分词正则对 NBSP 的空白定义不一致，导致仅含 NBSP 的输入触发数组越界；公开的布雷器注入点只校验了首击格本身而未验证整个保护圈。修复分别采用显式计时状态标志、统一的 `TextNormalizer`、服务层对九宫格不变量的完整校验，并补充了回归测试。完整记录见 [`docs/bug-audit.md`](docs/bug-audit.md)。

## 可选扩展方向

当前版本聚焦任务书要求与工程质量。若继续迭代，可以考虑加入双击/和弦快速展开、单步悔棋、自定义棋盘规格、可复现随机种子与更丰富的终端画面；这些扩展都可以在现有 `MinePlacer`、`MinesweeperGame` 与视图边界上继续演进。
