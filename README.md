<img src="docs/project-cover.png" width="100%" alt="学进度 · BiliProgress">

<div align="center">

[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-136451?style=flat-square)](AndroidManifest.xml)
[![Java](https://img.shields.io/badge/Java-JDK%2017-35595B?style=flat-square)](build.ps1)
[![MIT](https://img.shields.io/badge/License-MIT-F5C36A?style=flat-square)](LICENSE)

**[下载测试版 APK](https://github.com/pythonwalden/biliprogress/releases/download/v0.3.0/BiliProgress.apk)　·　[阅读 6 页真机开发教程](docs/codex-huawei-android.pdf)　·　[作者主页](https://huangzhenyang.cn/#biliprogress)**

</div>

## 整门课程的播放进度

学进度通过 Android MediaSession 读取 B 站当前分集和播放位置，将已跨过的分集时长与当前进度相加，换算为整门课程的时间轴位置。全屏播放时悬浮条保持可见，触摸操作直接传给播放器。

[课程时间轴](src/Course.java)和已记录的观看时长分开计算。跳到后面的章节会改变时间轴位置，不代表此前的内容都已看完。

例如一门 7 讲的课总长 1 小时 35 分 08 秒。第一讲长 3 分 32 秒，第二讲看到 5 分 24 秒，整门课就到了 **08:56 / 01:35:08**，顶部显示 **9.3%**。

| 你想知道什么 | 看哪里 | 回退或跳讲时 |
| --- | --- | --- |
| 播到了整门课的哪个位置 | 顶部悬浮条 | 跟随当前播放位置 |
| 记录过多少内容 | 主界面「记录已学」 | 累加每讲最远位置，跳过整讲不会标为完成 |

## 三步开始

1. 安装 [v0.3.0 测试版](https://github.com/pythonwalden/biliprogress/releases/tag/v0.3.0)，在 B 站播放或暂停一个课程视频。
2. 打开学进度，允许「显示在其他应用上层」，并在「通知使用权」里开启学进度。**通知使用权允许应用访问通知**，本项目仅查询媒体会话，不处理通知正文。
3. 返回 B 站。匹配成功后，进度条和百分比会出现在顶部中央。回主界面可关闭悬浮窗、校准进度或管理多门课程。

> 在华为 MRR-W39（API 31）与 B 站 HD 上验证了空课程库识别、播放、暂停和全屏布局。其他设备、视频比例及客户端版本可能不同。应用按 16:9 视频估算黑边，没有黑边时可能覆盖画面上沿。

### 没有出现进度条？

先检查通知使用权，再让 B 站播放几秒。应用通过系统媒体会话匹配本地课程，找不到时尝试用媒体编号向 B 站请求公开目录。若无媒体会话、标题不匹配或请求受限，可以分享视频链接到学进度，或手动录入。未匹配时会隐藏悬浮条。

## 手动计时

若 B 站不提供播放位置，可在主界面按「手动计时 · 1×」，从当前讲已保存位置开始累加。视频暂停或离开时请点「暂停手动计时」，应用随后恢复尝试自动识别。此模式无法感知视频暂停、快进或倍速。切换课程、切换讲次或到达本讲末尾会停止计时。

## 数据和限制

记录进度为各讲最远播放位置之和除以总时长，快进计入、回看不重复，倍速按视频时间计算。播放位置根据系统最近报告的位置、时间和倍速推算，依赖 B 站正确更新状态。手动下调时建议先关闭悬浮窗。进度存储在应用私有 SharedPreferences，关闭悬浮窗时保存，运行中有变化则约每 5 秒保存一次。卸载会清除进度。

可选的「导入观看历史 JSON」会提供浏览器入口。用已登录 B 站的浏览器打开该地址，若正常返回 JSON，可复制响应后返回应用重新点导入并粘贴。只取当前页（最多 30 条），仅按 BV 和 cid 匹配、向前更新。历史可能缺失，不支持自动同步。不要粘贴 Cookie 或将历史发送给他人。应用没有后端，网络请求仅用于短链接和视频目录。

## 用 Codex 和华为平板开发 APK

[打开 PDF 教程](docs/codex-huawei-android.pdf) · 从 USB 调试、ADB 授权到覆盖安装，附带真机排错命令与可直接使用的 Codex 提示词。

| 文件 | 负责的功能 |
| --- | --- |
| [FloatPanel.java](src/FloatPanel.java) | 媒体会话、自动匹配与悬浮窗 |
| [Course.java](src/Course.java) | 合集和多 P 解析、进度与时间换算 |
| [Library.java](src/Library.java) | 本地课程及进度持久化 |
| [Check.java](tests/Check.java) | 21 项离线断言和可选的联网验证 |

### Windows 构建

使用 PowerShell 7、JDK 17、curl.exe 和 tar.exe。工具下载至项目内 .tools，不修改系统 SDK 配置。已有本地工具时可跳过 setup.ps1。

~~~powershell
./setup.ps1
./test.ps1
# 可选联网测试
./test.ps1 BV1qW4y1a7fU
./build.ps1
.tools/platform-tools/adb.exe devices
~~~

联网测试使用公开课程的 164 个分 P 和 114020 秒作为快照，若课程被修改需重新核对。构建脚本生成本地 debug.keystore 及 BiliProgress.apk。请保留签名文件以便覆盖升级，不要公开密钥。GitHub 测试包使用调试签名，自行构建的 APK 通常无法直接覆盖它。

## 许可与说明

[MIT License](LICENSE) · [黄震阳](https://huangzhenyang.cn/) 开发的非官方个人项目，与哔哩哔哩无隶属关系。公开网页及内部接口可能变动。反馈问题请附系统版本、客户端版本与复现步骤，移除序列号、Cookie 和个人观看记录。
