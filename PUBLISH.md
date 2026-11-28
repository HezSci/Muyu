# 如何发布幕语到 GitHub

源码和安装包分别发布：**仓库放可浏览的源文件，Release 放可安装的 APK**。这个工程包含手动构建工作流，不会自动发布，也不附带私有签名密钥。

## 第一次上传：不用插件

1. 在 [GitHub 新建仓库](https://github.com/new)，例如 `Muyu`。可以先设为 Private，确认准备好再公开。公开之前，请核对第三方组件与分词表的许可及声明；如果要授权他人使用你自己的代码，再选择合适的许可证。
2. 解压下载的 `Muyu-0.7.0-source.zip`。仓库根目录应直接看到 `settings.gradle.kts`、`gradlew`、`app/`、`gradle/`、`.gitignore` 和 `.github/`，**不要把整个 ZIP 当源码上传，也不要多套一层 Muyu 目录**。
3. 在仓库里点 **Add file → Upload files**（空仓库点 **uploading an existing file**），拖入工程内容后提交。要包含隐藏的 `.github/workflows/android.yml`；手机浏览器不支持上传整个目录时，可以用下面的 Git 方案，不必把文件都传到同一层。
4. 在仓库 **Releases → Draft a new release**，新建标签 `v0.7.0`，目标选刚提交的分支，附上新版 APK，填写版本说明，再点 **Publish release**。

## 用 Operit 终端维护（需要 Git 和账号授权）

先在终端检查 `git --version`。没有 Git 时按当前终端发行版安装，或改用已经装好 Git 的电脑。在下面这个**首次推送到空仓库**的例子中，从解压后的工程根目录运行；如果仓库已有 README 或提交，请先 clone 到新目录再合入源码，不要强推。

```sh
git init -b main
git status --short --untracked-files=all
# 确认只有工程源码、资源、示例、文档、工作流及 Gradle wrapper 后：
git add .
git diff --cached --stat
git commit -m "Publish Muyu 0.7.0 source"
git remote add origin https://github.com/你的用户名/Muyu.git
git push -u origin main
```

首次提交若提示缺少身份，请用 `git config user.name` / `git config user.email` 配置本仓库的提交身份。HTTPS 认证用受支持的凭据管理器或 GitHub CLI 的浏览器登录（已安装 `gh` 时可用 `gh auth login`、`gh auth setup-git`），也可以配置 SSH。**不要把 token 写进远端 URL、源码、聊天或脚本。** 不要添加 `.work/`、`local.properties`、签名密钥或 API Key。只上传源码包内的工程，不上传整个 Operit 会话目录。

## 检查构建

进入 **Actions → Build Muyu Android → Run workflow**。如仓库禁用 Actions，需要由仓库管理员启用。此工作流会运行单元测试、生成 debug APK 并保存为构建产物；它不会自动创建 Release。临时 runner 的 debug 签名不保证与现在的 APK 一致，不要把每次 CI 的 APK 当成可覆盖更新的正式版。面向公众长期分发前，请规划稳定的 release 签名，私钥不要提交到仓库。

官方文档：[上传文件](https://docs.github.com/en/repositories/working-with-files/managing-files/adding-a-file-to-a-repository) · [创建 Release](https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository) · [手动运行工作流](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow)。