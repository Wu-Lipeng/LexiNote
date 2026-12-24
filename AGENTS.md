# LexiNote 项目协作指令

## Android 测试版发布

对 `android-app/` 的功能性修改完成后，必须按以下流程交付测试版，除非用户明确要求不发布或仅要求诊断：

1. 递增 `android-app/app/build.gradle.kts` 中的 `versionCode`，并将 `versionName` 设为新的 `-beta.N` 测试版本；同步更新 `android-app/README.md` 中的版本号。
2. 在 `android-app/` 目录运行 `./gradlew testDebugUnitTest assembleDebug`；仅在测试与构建均成功后继续。
3. 提交本次改动，提交信息说明功能或修复内容。
4. 推送 `main`，创建并推送匹配版本的标签 `android-v<versionName>`，以触发 `.github/workflows/android-release.yml`。
5. 确认 GitHub Actions 已开始运行，并向用户报告测试版发布状态与构建链接。

不得仅生成本地 Debug APK 就将 Android 功能更新视为交付完成。

## Zotero 插件自动测试与本机安装

用户已授权：每次完成 Zotero 插件更新后，执行以下步骤，除非用户明确要求仅诊断或不安装：

1. 自动运行与改动相关的测试，检查结果，并构建对应版本的 XPI 测试包。测试或构建失败时先修复问题，不安装未通过验证的版本。
2. 自动将测试版安装到用户当前使用的 Zotero，并核实插件已启用且安装版本正确。
3. 尽可能在实际 Zotero 中验证本次修改涉及的功能；需要测试数据时优先使用隔离环境，避免擅自更改用户现有数据或远端文件。
4. 向用户报告测试、安装和实际功能验证结果；若某一步受阻，说明具体原因和未验证的范围。

本机安装测试版不代表发布正式版；正式发布仍须按用户要求执行。
