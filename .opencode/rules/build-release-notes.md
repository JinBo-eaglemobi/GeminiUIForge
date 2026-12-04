---
description: Gradle 依赖管理、版本生成 (ProjectConfig)、GitHub Actions CI 发布、Android 签名与环境脚本规范
globs: ["*.gradle.kts", "gradle/**", ".github/workflows/**", "gradle.properties", "shared/**/scripts/**"]
---

# 代码生成、版本与发布 CI

> **按需加载触发说明**：当涉及 `ProjectConfig.kt` 版本生成、GitHub Actions 发布 Tag（`.github/workflows/release.yml`）、Android 签名配置提示、依赖管理（`gradle/libs.versions.toml`）、本地抠图 Python 脚本、桌面端 JVM 启动参数（`app.vmoptions`）、Git 提交规范或项目参考文档查阅时，必须读取并遵循本规范。

- **版本生成**：`shared/build.gradle.kts` 的 `generateProjectConfig` 任务在构建时生成 `shared/build/generated/.../ProjectConfig.kt`（提供 `ProjectConfig.VERSION`），勿手动编辑。版本号推导链：`-PversionName=x.y.z` > `GITHUB_REF_NAME` > `git describe --tags` > `1.0.0`。
- **CI 按需发布**：`.github/workflows/release.yml` 通过 Git Tag 触发（也支持 `workflow_dispatch`）：
  | 标签格式 | 触发行为 |
  | :--- | :--- |
  | `v1.0.0` | 全平台构建（Win exe/msi/jar/zip、Mac dmg/zip、Android apk） |
  | `v1.0.0-win` | 仅 Windows |
  | `v1.0.0-mac` | 仅 macOS |
  | `v1.0.0-android` | 仅 Android |
- **Android 签名提示**：`gradle.properties` 中的 `KEY_STORE_*` 属性与根目录 `app.jks` 未接入任何构建脚本，CI 产出未签名测试 APK；勿在文档或代码中复制这些签名配置值。
- **依赖管理**：统一使用 Version Catalog（`gradle/libs.versions.toml`），仓库源配置为 Aliyun 镜像 + `mavenLocal`，新增依赖走 Catalog 并显式声明版本。
- **环境与辅助资料**：
  - 抠图依赖本地 Python 环境（`rembg`/`pillow`），脚本位于 `shared/src/commonMain/resources/scripts/remove_bg.py`（应用内置自检与安装）；
  - 桌面端运行时读取 `~/.uiforge/app.vmoptions` 覆盖 JVM 参数；
  - 单 `master` 分支，提交信息遵循 Conventional Commits 且描述用中文（如 `feat(workspace): 重构旋转按钮组件支持双状态独立配置`）；
  - 参考文档：`README.md`（注意其中 wasm 命令已过时）、`RELEASE_GUIDE.md`、`shared/src/commonMain/resources/HELP.md`。
