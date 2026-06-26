# 宝宝智听 Baby ZhiTing

宝宝智听是一款 Android 婴儿哭声识别 APK。应用支持本地录音、音频导入、哭声原因推测、安抚建议、用户反馈反哺和哭闹趋势看板，目标是帮助家长更快记录和排查宝宝哭闹原因。

> 重要说明：本项目是育儿辅助工具，不是医疗诊断工具。识别结果只能作为家庭照护参考，不能替代医生、护士或专业育儿人员判断。

## 项目状态

- PRD 已确认。
- Android Debug APK 已构建。
- 首页 UI 已参考产品稿完成改版。
- 支持本地录音、导入音频、历史记录、反馈和数据看板。
- 当前模型为本地音频特征基线，真实婴儿哭声数据下载与训练仍等待联网审批恢复。

## 核心功能

- 本地录音识别：采集 8 秒婴儿哭声并进行本地分析。
- 音频导入识别：支持导入音频，当前优先支持 PCM WAV。
- 5 类原因推测：饥饿、困倦、胀气或需要拍嗝、腹部不适、一般不舒服。
- 安抚建议：根据识别结果给出喂奶检查、拍嗝、换尿布、抱哄、观察体温等建议。
- 模型反哺：用户可标记“准确”或修正真实原因，作为未来模型优化数据。
- 历史记录：本地保存识别结果、置信度、反馈状态和备注。
- 数据看板：统计今日哭闹次数、高发时间段、主要原因分布、近 7 天趋势和反馈准确率。
- 隐私优先：默认本地识别，不上传婴儿音频；原始音频默认不保存。

## 技术栈

- Android 原生应用
- Java
- Gradle / Android Gradle Plugin
- 本地 SharedPreferences 数据存储
- AudioRecord 录音
- Android Vector / PNG 资源

## 项目结构

```text
baby-cry-reason-apk/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/song/babyzhiting/MainActivity.java
│       └── res/
├── docs/
│   ├── PRD.md
│   ├── DATA_STATUS.md
│   └── GITHUB_SYNC.md
├── gradle/wrapper/
├── build.gradle
├── settings.gradle
├── gradlew
├── gradlew.bat
└── README.md
```

## 本地构建

环境要求：

- JDK 17
- Android SDK
- Gradle Wrapper

在项目根目录执行：

```powershell
cd H:\AI\Codex\baby-cry-reason-apk
.\gradlew.bat assembleDebug
```

构建成功后，APK 输出路径：

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 数据与模型说明

当前 APK 内置的是本地音频特征基线，用于跑通端侧识别和产品闭环。它会根据音频能量、静音比例、过零率和爆发性等基础特征给出原因排序。

真实数据训练计划：

1. 联网获取 Donate-a-Cry Corpus 或其他许可明确的真实婴儿哭声数据集。
2. 记录数据来源、许可证、标签分布和校验信息。
3. 训练 5 分类哭声原因模型。
4. 评估 Top-1、Top-2、precision、recall、F1。
5. 导出端侧模型并替换当前基线分类器。

详情见：

- [docs/DATA_STATUS.md](docs/DATA_STATUS.md)
- [docs/PRD.md](docs/PRD.md)

## 隐私与安全

- 默认本地识别，不上传音频。
- 默认不保存原始录音。
- 用户反馈默认只保存在本机。
- 如果未来支持云端模型优化，需要增加明确授权、匿名化说明和删除机制。
- 不采集宝宝姓名、出生日期、家庭地址等敏感信息。

## 免责声明

宝宝智听仅用于家庭育儿辅助参考，不能用于医疗诊断。

如果宝宝出现持续尖锐哭声、发热、呼吸异常、反复呕吐、明显嗜睡、抽搐、外伤、拒奶或精神状态异常等情况，请及时联系医生或专业医疗人员。

## 路线图

- 接入真实婴儿哭声数据集。
- 训练并导出端侧 TFLite 模型。
- 支持更多音频格式的稳定导入。
- 增加模型版本管理。
- 优化反馈数据导出格式。
- 发布正式 Release APK。

## GitHub 同步

同步和发布说明见：

- [docs/GITHUB_SYNC.md](docs/GITHUB_SYNC.md)

## 许可证

当前暂未指定开源许可证。使用、修改或分发前请先确认项目授权方式以及未来数据集许可证限制。

