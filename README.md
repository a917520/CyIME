# 语桥输入法（YuQiao IME）

**语桥输入法** 是基于 [Cyletix/CyIME](https://github.com/Cyletix/CyIME) 的非官方双语双栏修改版，遵循 GNU GPLv3，原项目作者及贡献者保留其版权。本仓库（<https://github.com/a917520/CyIME>）不是官方仓库，不代表原作者发布。

- 应用名：**语桥输入法**（YuQiao IME）
- 包名：`com.yuqiao.ime`（与官方 `com.cyletix.cyime` 不同，可并存安装，数据不自动继承）
- 版本号：`基础版本.构建号`（例如 `1.16.13.6`），使用独立 release 签名，不使用官方版本号
- 上游来源：`Cyletix/CyIME`（`main`）；保留上游的 [AI 使用声明](AI-NOTICE.md)
- 官方版下载：[Cyletix/CyIME Releases](https://github.com/Cyletix/CyIME/releases)；本修改版下载：[本仓库 Releases](https://github.com/a917520/CyIME/releases)

标「默认关」的功能可在设置中开启。以下基础功能来自 CyIME，并加入语桥输入法的双语双栏修改；本修改版新增/修改的完整说明见 `docs/usage.md` 与 Releases。

## 功能说明

下面写「默认关」的功能要在设置里自己打开。

**中文**

- 全拼 26 键、九键、14 键，词库用雾凇拼音；可下载整句模型（九键、14 键、26 键、双拼都用），长句逐键选词。
- 双拼：内置小鹤、首道、自然码、智能ABC、拼音加加、微软双拼，可以复制修改或新建自己的方案；每个双拼方案都有 14 键版本，小鹤、首道和自建方案另有九键版本（默认关）。
- 笔画、仓颉五代、仓颉速成、注音大千键盘随包，五笔 86、五笔 98 在「扩展 › 方案」下载（约 2 MB），都在「语言与方案」里启用。
- 繁体输出（按台湾用字，默认关）、模糊音（默认关）、生僻字（默认关）、中英混输（默认关）、中文滑行输入（默认关）。
- 候选可显示拼音或中英释义；26 键能纠正多打、少打的字母，纠错候选不抢第一位。
- 双语双栏输入（默认关）：中文候选上方显示译文、下方显示中文；点按上屏中文，在候选上向上滑动上屏译文。可在「候选词 → 双栏输入」选择翻译方案（离线词典 / 插件翻译 / 词典 + 插件翻译）和翻译类型（原文中文 → 译文语言，支持 English、日本語、한국어）；离线词典目前只做中译英，插件方案复用翻译插件配置，配了 API 优先在线、没配自动使用离线翻译模型。展开「更多候选」也显示译文：打字停止后按设置的延迟（0–1000 毫秒，可改）开始，每次最多翻前 20 个词（可设置）；展开页和展开状态下的顶栏长按有译文候选直接输出译文，收起状态长按保留原固定/删除卡片。在线翻译返回的译文自动记入「自学习词库」（按语言方向和在线模型区分；管理时先选模型词库再显示具体词并可搜索；模型词库可改名（仅显示别名，不改学习路径），名称下方显示实际模型与链接，具体词条不重复显示模型信息；词条可改原文/译文及两种语言，模型词库内可用多行手动弹窗添加自定义词汇（仅新增用多行）；可管理/导入导出），之后查询最优先使用且无防抖延迟；输出译文时选中的中文原词照常进用户词库调频。独立于候选注释开关。
- 词库页：自己的短语、导入 TXT／搜狗／QQ／Rime 词库、删掉的候选、查词；带动漫、游戏、编程、数学等分类词库（默认关）。
- 选词用固定测试集检查：题目主要取自公开的短信和对话语料，只用来打分，不参与训练和调参。
- 改词库、解码或排序时，首选率和每键耗时都和上一版对比，任一项超出允许范围就不合入。

**多语言**

- 英文：整词补全、滑行输入。
- 日语：罗马字 26 键和假名键盘，词库来自 rime-jaroomaji。
- 西班牙语：带 ñ、长按出重音字母、词表补全（默认关）。
- 德语、法语、意大利语、俄语、韩语、越南语、马来语：各有自己的键盘（默认关），在「语言与方案」里打开。

**手写、语音、文本表格识别**

- 手写：中文、英文、日语（假名和汉字）、数学公式（识别成 LaTeX）；中文、英文、日语一次可以写好几个字，支持 S Pen。
- 语音：本地离线识别，新装默认 SenseVoice（带标点、整句定稿）；下载 Paraformer 后边说边出字；另可下载 Zipformer、X-ASR、日语模型。长按空格按住说话。也可以填自己的在线识别接口，测试通过才会用。
- 拍照识字：在剪贴板里拍照或选图，离线识别出文字。

**实时字幕与无障碍**

- 把周围的话实时转成字幕，支持中文、英文、日语；自动分说话人，可以给说话人起名字。
- 后台浮窗、通话字幕、字幕记录（可搜索、分享，默认保留 3 天）、有人叫你名字时振动。桌面有单独的「字幕」图标。

**键盘与外观**

- 固定、悬浮、分体三种放法；悬浮键盘可以拖动、缩放、旋转；平板固定键盘可以从顶边把手拉成悬浮。
- 字母排列：QWERTY、Colemak、QWJRTK、Cyletix10、Typewise 风格蜂窝六边形，也可以自己排。
- 多套配色主题、玻璃效果、自己的图片做背景，按键形状可选圆角、方形、直角。
- 工具栏和菜单可以拖动排列；按键音、振动、滑动手势可调。
- 实体键盘：浮动候选栏、快捷键切换语言。

**剪贴板与同步**

- 剪贴板历史、固定、搜索、自定义分组，导出 TXT／Markdown／JSON；短信验证码在候选栏提示。
- 和 Windows 版 CyIME（还没公开）扫码配对后，两边剪贴板互相同步。
- Android 换机用手机 ZIP（包含自定义按键、符号预设、自建布局及其他设置）；只导出或迁移上下角标、滑动动作、固定符号栏和符号预设时，在「备份与恢复」用「自定义按键备份」（`.cyime-keys.json`）；和其他平台交换数据时，选择[跨端 JSON](docs/portable-backup.schema.json)，可以分别合并输入偏好、外观和个人数据。导出词库、短语、联想和选词记录前需开启「包含词库和学习记录」。
- 跨端 JSON 也可通过 WebDAV 手动上传和合并。文件未加密，不含账号、剪贴板和本机布局。导入新增的拼音词库后，到词库管理应用更改。

**扩展与设置**

- 设置搜索（认同义词、错别字、繁体字）、按设备推荐配置、性能档位。
- 扩展页可以下载输入方案和模型，也可以在插件市场按需安装 AI 翻译、帮写、智能回复和输入统计，或从文件导入 Lua 插件（`.xipk`）。

**本修改版重点增强（双语双栏与在线翻译自学习词库）**

- 双语双栏候选：中文在上、译文气泡在下；点按上屏中文，在候选上向上滑输出译文；展开「更多候选」页也显示译文。展开页与展开状态下的顶栏长按可输出译文，收起状态的顶栏长按保留原来的固定/删除/改词卡片。
- 译文来源：离线词典 / 插件翻译 / 词典 + 插件翻译；译文语言支持 English、日本語、한국어；插件方案复用翻译插件配置，已配在线 API 时优先在线，未配置或失败时使用离线模型。
- 翻译延迟与限额：模型翻译启动延迟可调 0–1000 毫秒（默认 300）；展开候选每次最多翻前 N 个词（默认 20，可调 5–50）；记忆词库/离线词典命中不受延迟与限额限制。
- 在线翻译自学习词库：在线翻译返回译文即记录（不需要等输出），按「语言方向 + 在线模型」区分，查询最优先且无延迟；支持改名（仅显示别名，不改模型标识与学习路径）、搜索原文/译文、编辑原文/译文/语言、多行手动添加自定义词汇、导入导出 TSV；具体词条不重复显示模型信息，模型名称下显示实际模型与链接。离线模型与离线词典的译文不记入。
- 输出译文时，选中的中文原词照常进入 Rime 用户词库学习；模型自动补的句末句号不会进入气泡或输出。

## 更新与更多

- **应用内更新**：设置 → 关于 → 检查更新 查询的是本仓库（`a917520/CyIME`）的 GitHub Releases，不再查询官方 CyIME 或魔搭的更新源；下载后会核对包名、版本、哈希和签名，再交给系统安装。本修改版与官方 CyIME 包名不同，不会互相覆盖。
- **自动发布**：`Build and Release YuQiao APK` 工作流在应用源码/构建相关文件变化时（push 或上游同步后）自动构建 `assembleRelease`、签名并发布 GitHub Release，tag 形如 `yuqiao-v1.16.13.6`，上传 `YuQiao-<版本>-arm64-v8a.apk`。纯 README/docs 等说明性修改不会触发构建。
- **自动同步上游**：`Sync upstream into bilingual branch` 每天（北京时间 02:00）检查 `Cyletix/CyIME` 的 `main`；只有官方有新提交才合并并推送；无变化时不推送、不构建、不发布。上游有冲突时任务失败，保留当前分支不动，需要手动解决。
- **手动触发**：GitHub → Actions → `Build and Release YuQiao APK` / `Sync upstream into bilingual branch` → Run workflow。
- **使用说明**：[docs/usage.md](docs/usage.md)（双语双栏、自学习词库、设置项、导入导出等）
- **问题反馈**：[本仓库 Issues](https://github.com/a917520/CyIME/issues)
- **原项目**：[Cyletix/CyIME](https://github.com/Cyletix/CyIME)；[上游贡献指南](CONTRIBUTING.md)

## 构建

```bash
# 克隆本修改版（默认分支即 feat/bilingual-dual-row-input，含子模块）
git clone --recursive -b feat/bilingual-dual-row-input https://github.com/a917520/CyIME.git
cd CyIME
git submodule update --init --recursive

# 调试包 / 发布包（发布包由 CI 使用独立签名密钥）
./gradlew assembleDebug
./gradlew assembleRelease
```

需要 JDK 17、Android SDK、NDK `29.0.14206865`、CMake 与 Ninja。首次构建会联网获取雾凇拼音、日语/手写/语音等依赖并按 SHA-256 校验。

说明：上游 `prepareOfflineTranslateLibraries` 当前在 models Release 上暂时 404；本仓库在 `app/src/main/jniLibs/arm64-v8a/libcytranslate.so` 带了可用的预编译库，手动构建 release 时可加 `-x prepareOfflineTranslateLibraries` 跳过该下载校验任务（GitHub Actions 已这样配置）。发布签名密钥仅存于仓库 Actions Secrets（`YUQIAO_SIGNING_KEY_BASE64`、`YUQIAO_KEYSTORE_PASSWORD`、`YUQIAO_KEY_ALIAS`、`YUQIAO_KEY_PASSWORD`），不在源码中。

技术栈：Kotlin · Jetpack Compose · Material 3 · librime（JNI / C++）· ONNX Runtime · sherpa-onnx · OpenCV

源码内部命名沿用上游 `com.kingzcheung.xime`（namespace）；对外安装身份是 `com.yuqiao.ime`。

## 鸣谢

CyIME 用到了下面这些项目、数据和模型，感谢作者们的工作。许可证全文和版权声明见 `app/src/main/assets/NOTICE.txt`、`app/src/main/assets/licenses/` 和各方案目录下的 NOTICE 文件；应用里在「设置 › 关于 › 鸣谢」和「开源许可证」。

| 项目 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [Xime](https://github.com/ximeiorg/Xime) | Kingz Cheung | CyIME 基于 Xime 2.8.5 版本开发 | GPL-3.0 |

核心依赖：[librime](https://github.com/rime/librime)、[雾凇拼音](https://github.com/iDvel/rime-ice)、[sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx)、[SenseVoice](https://github.com/FunAudioLLM/SenseVoice)、[Paraformer](https://github.com/modelscope/FunASR)、[ochwpro](https://www.modelscope.cn/models/bikeand/ochwpro)、[PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR)、[ONNX Runtime](https://github.com/microsoft/onnxruntime)、[LCCC](https://github.com/thu-coai/CDial-GPT)。

## 完整清单（含作者、用途和许可证）

### 输入引擎

| 项目 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [librime](https://github.com/rime/librime)（经 [ximeiorg/librime](https://github.com/ximeiorg/librime)） | 佛振（lotem）及 Rime 社区 | 输入引擎 | BSD-3-Clause |
| [librime-lua](https://github.com/hchunhui/librime-lua) | hchunhui | 方案里的 Lua 脚本 | BSD-3-Clause |
| [librime-octagram](https://github.com/lotem/librime-octagram) | 佛振（lotem） | 九键语法模型 | GPL-3.0 |
| [librime-predict](https://github.com/rime/librime-predict) | Rime | 联想 | BSD-3-Clause |
| [OpenCC](https://github.com/BYVoid/OpenCC) | BYVoid（Carbo Kuo） | 简繁转换 | Apache-2.0 |
| [Boost](https://www.boost.org) | Boost 社区 | librime 依赖 | BSL-1.0 |
| [glog](https://github.com/google/glog) | Google | librime 依赖 | BSD-3-Clause |
| [yaml-cpp](https://github.com/jbeder/yaml-cpp) | Jesse Beder | librime 依赖 | MIT |
| [LevelDB](https://github.com/google/leveldb) | Google | librime 依赖 | BSD-3-Clause |
| [marisa-trie](https://github.com/s-yata/marisa-trie) | Susumu Yata | librime 依赖 | BSD-2-Clause 或 LGPL-2.1 |
| [Snappy](https://github.com/google/snappy) | Google | librime 依赖 | BSD-3-Clause |

### 词库与方案

| 项目 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [雾凇拼音](https://github.com/iDvel/rime-ice) | iDvel（Dvel） | 全拼、小鹤双拼、九键、14 键的词库和方案 | GPL-3.0 |
| [万象语言模型](https://github.com/amzxyz/RIME-LMDG) | amzxyz | 九键语法增强（可下载） | CC BY 4.0 |
| [rime-wubi](https://github.com/kingzcheung/rime-wubi)（fork 自 [rime-wubi86-jidian](https://github.com/KyleBing/rime-wubi86-jidian)） | kingzcheung；KyleBing | 五笔 86 方案、手写的五笔反查 | Apache-2.0 |
| [rime-wubi98](https://github.com/cz-archive/rime-wubi98) | cz-archive | 五笔 98（可下载） | GPL-3.0 |
| [ChaiPUA 字体](https://github.com/tansongchen/input) | 谭淞宸（tansongchen） | 显示五笔字根等扩展区字符 | 未标明 |
| [遍黑体 Plangothic](https://github.com/Fitzgerald-Porthmouth-Koenigsegg/Plangothic-Project) | Plangothic Project | 补字字体（改名 CyIME Han Ext）：手机字体没有的扩展区字（𰻝 biang 等）在候选里正常显示 | SIL OFL 1.1 |
| [rime-stroke](https://github.com/rime/rime-stroke) | 四季的風、雪齋、Kunki Chou、宋天 | 笔画方案 | LGPL-3.0 |
| [Cangjie5](https://github.com/Jackchows/Cangjie5) | Jackchows；倉頡之友·馬來西亞 | 仓颉五代码表 | MIT |
| [rime-cangjie](https://github.com/rime/rime-cangjie)、[rime-bopomofo](https://github.com/rime/rime-bopomofo) | Rime | 仓颉、注音方案的写法参照 | LGPL-3.0 |
| [小麦注音](https://github.com/openvanilla/McBopomofo) | OpenVanilla | 台湾词、读音和词频 | MIT |
| [rime-jaroomaji](https://github.com/lazyfoxchan/rime-jaroomaji) | lazy fox chan | 日语方案和词库 | Apache-2.0（词库另附 Mozc、JMdict 许可） |
| [FrequencyWords](https://github.com/hermitdave/FrequencyWords) | Hermit Dave | 西班牙语补全词表 | MIT；词表 CC BY-SA 4.0 |
| [搜狗细胞词库](https://pinyin.sogou.com/dict/) | 搜狗及词库作者 | 分类词库（应用内从搜狗下载） | 版权归原作者 |

### 候选释义

| 项目 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [ECDICT](https://github.com/skywind3000/ECDICT) | skywind3000（Linwei） | 英→中释义 | MIT |
| [CC-CEDICT](https://www.mdbg.net/chinese/dictionary?page=cc-cedict) | MDBG | 中→英释义 | CC BY-SA 4.0 |
| [opus-mt-zh-en](https://huggingface.co/Helsinki-NLP/opus-mt-zh-en) | Helsinki-NLP | 常见短语的参考译文（电脑上离线生成） | CC BY 4.0 |

### 语料（训练 CyIME 自己的模型）

| 语料 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [LCCC](https://github.com/thu-coai/CDial-GPT) | 清华大学 CoAI 小组 | 整句模型、联想底表、26 键词频 | MIT |
| [OpenSubtitles](https://opus.nlpl.eu/OpenSubtitles/corpus/version/OpenSubtitles) | opensubtitles.org；OPUS | 整句模型、联想底表的口语部分 | 未标明 |
| [Tatoeba](https://tatoeba.org/) | Tatoeba 贡献者 | 英文滑行和下一词的词频、词对（只存统计） | CC BY 2.0 FR |
| [Taskmaster-1](https://github.com/google-research-datasets/Taskmaster) | Google | 英文滑行和下一词的口语词对（只存统计） | CC BY 4.0 |
| [MathWriting](https://github.com/google-research/google-research/tree/master/mathwriting) | Google | 公式手写模型 | CC BY-NC-SA 4.0 |

### 语音

| 项目 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) | k2-fsa（新一代 Kaldi） | 语音识别、断句、声纹运行库和模型导出 | Apache-2.0 |
| [Silero VAD](https://github.com/snakers4/silero-vad) | Silero | 语音断句 | MIT |
| [SenseVoice](https://github.com/FunAudioLLM/SenseVoice) | 阿里巴巴 FunAudioLLM | 多语言识别、整句定稿 | FunASR 模型许可（需署名） |
| [Paraformer](https://github.com/modelscope/FunASR) | 阿里巴巴达摩院 FunASR | 中英流式识别 | Apache-2.0 |
| [Zipformer 中文](https://github.com/k2-fsa/sherpa-onnx) | k2-fsa | 中文流式识别 | Apache-2.0 |
| [X-ASR zh-en](https://huggingface.co/GilgameshWind/X-ASR-zh-en) | GilgameshWind | 中文整句定稿（可下载） | Apache-2.0 |
| [ReazonSpeech k2 v2](https://huggingface.co/reazon-research/reazonspeech-k2-v2) | Reazon Research | 日语识别 | Apache-2.0 |
| [3D-Speaker CAM++](https://github.com/modelscope/3D-Speaker) | 阿里巴巴 3D-Speaker | 字幕区分说话人 | Apache-2.0 |

### 手写与识字

| 项目 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [ochwpro](https://www.modelscope.cn/models/bikeand/ochwpro) | bikeand | 中文手写识别 | MIT |
| [Make Me a Hanzi](https://github.com/skishore/makemeahanzi) | Shaunak Kishore | 生僻字模板的笔顺、部件（电脑上离线生成） | Arphic；字典 LGPL-3.0 |
| [AnimCJK](https://github.com/parsimonhi/animCJK) | parsimonhi | 生僻字模板的笔顺（电脑上离线生成） | Arphic |
| [cjkvi-ids](https://github.com/cjkvi/cjkvi-ids) | CJKVI（数据源自 CHISE） | 生僻字按部件拼笔顺（电脑上离线生成） | GPL-2.0 |
| [KaTeX](https://github.com/KaTeX/KaTeX) | KaTeX 作者 | 显示手写公式 | MIT |
| [PaddleOCR PP-OCRv5](https://github.com/PaddlePaddle/PaddleOCR) | PaddlePaddle | 拍照识字模型 | Apache-2.0 |
| [RapidOCR](https://github.com/RapidAI/RapidOCR) | RapidAI | 识字模型的 ONNX 版本 | Apache-2.0 |
| [OpenCV](https://github.com/opencv/opencv) | OpenCV | 拍照识字的图像处理 | Apache-2.0 |

### 翻译与推理

| 项目 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [ONNX Runtime](https://github.com/microsoft/onnxruntime) | Microsoft | 手写、联想、识字等模型推理 | MIT |
| [slimt](https://github.com/jerinphilip/slimt) | Jerin Philip；David Ventura | 离线翻译引擎 | GPL-2.0 |
| [Firefox 翻译模型](https://github.com/mozilla/translations) | Mozilla | 中英、英日离线翻译，中日互译在本机经英语中转（可下载） | MPL-2.0 |
| [UER-py](https://github.com/dbiir/UER-py) 中文 RoBERTa | UER 团队 | 九键整句打分（已停用，词表仍在包里） | Apache-2.0 |

### Android 库

| 项目 | 作者 | 用途 | 许可证 |
| --- | --- | --- | --- |
| [Kotlin](https://kotlinlang.org)、[kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) | JetBrains | 开发语言、数据读写 | Apache-2.0 |
| [Jetpack Compose 与 AndroidX](https://developer.android.com/jetpack/androidx)（含 CameraX、Room） | Google | 界面、相机、数据库 | Apache-2.0 |
| [Material Components](https://github.com/material-components/material-components-android) | Google | 界面控件 | Apache-2.0 |
| [OkHttp](https://github.com/square/okhttp) | Square | 下载 | Apache-2.0 |
| [Coil](https://github.com/coil-kt/coil) | Coil 作者 | 图片加载 | Apache-2.0 |
| [kaml](https://github.com/charleskorn/kaml) | Charles Korn | 读写 YAML | Apache-2.0 |
| [ZXing](https://github.com/zxing/zxing) | ZXing 作者 | 配对二维码 | Apache-2.0 |
| [exp4j](https://github.com/fasseg/exp4j) | Frank Asseg | 计算器 | Apache-2.0 |
| [Apache Commons Compress](https://commons.apache.org/proper/commons-compress/) | Apache 软件基金会 | 解压 | Apache-2.0 |
| [LuaJ](https://github.com/luaj/luaj) | LuaJ 作者 | 插件运行时 | MIT |
| [sora-editor](https://github.com/Rosemoe/sora-editor) | Rosemoe | 方案文件编辑器 | LGPL-2.1 |

### 设计参考

| 产品 | 参考内容 |
| --- | --- |
| [三星键盘](https://www.samsung.com/) | 键盘整体的交互和外观 |
| [Gboard](https://play.google.com/store/apps/details?id=com.google.android.inputmethod.latin) | 键盘交互和外观，如大屏工具栏 |
| [首道双拼](https://sspai.com/post/108949) | 内置双拼方案 |
| [小鹤双拼/音形](https://flypy.cc/) | 内置双拼方案 |
| 自然码 | 内置双拼方案 |
| 微软双拼 | 内置双拼方案 |
| 智能ABC | 内置双拼方案 |
| 拼音加加 | 内置双拼方案 |
| [Colemak](https://colemak.com/) | Colemak 字母布局 |
| [Typewise](https://www.typewise.app/) | 蜂窝六边形布局 |

## 许可证

[GPLv3](LICENSE)。CyIME 自 2026-09-21 起基于 [Xime](https://github.com/ximeiorg/Xime)（GPL-3.0）独立开发，源文件中原有的版权声明照常保留。第三方组件、数据和模型按各自的许可证分发，见上面的鸣谢和 `app/src/main/assets/NOTICE.txt`。注意公式手写模型的训练数据 MathWriting 为 CC BY-NC-SA 4.0，不能用于商业用途。

作者不同意 Anthropic 和 Claude 读取、爬取本仓库或用它训练，见 [AI 使用声明](AI-NOTICE.md)。这不改变 GPLv3。
