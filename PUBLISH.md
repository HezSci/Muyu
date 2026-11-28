# 幕语发布清单

本项目在 [HezSci/Muyu](https://github.com/HezSci/Muyu) 维护。源码提交到仓库，供安装的 APK 放在 [Releases](https://github.com/HezSci/Muyu/releases)。工程代码采用 [MIT 许可证](LICENSE)，分词表的第三方声明见 [TIKTOKEN-LICENSE.txt](TIKTOKEN-LICENSE.txt)。

## 1. 从对应源码构建

在 `app/build.gradle.kts` 中递增 `versionCode` 并设置三段式 `versionName`。用 JDK 17、Android SDK 35 在仓库根目录执行：

```sh
sh gradlew --no-daemon --max-workers=1 :app:testReleaseUnitTest :app:assembleRelease
```

默认产物是 `app/build/outputs/apk/release/app-release-unsigned.apk`。这是 release 变体，但还不能分发安装。Actions 中的手动工作流只测试、构建并保存未签名产物，不持有发布私钥，不会创建 Release。

## 2. 签名与升级验证

使用 Android SDK Build Tools 的 `apksigner` 和维护者持有的密钥签名。以下示例中的 `VERSION`、`KEYSTORE` 和 `ALIAS` 指向本次版本和本机签名材料；让工具交互式询问密码。私钥、密码和 API Key 不进仓库、源码包或 Release。

```sh
apksigner sign --ks "$KEYSTORE" --ks-key-alias "$ALIAS" \
  --out "Muyu-$VERSION-release.apk" app/build/outputs/apk/release/app-release-unsigned.apk
apksigner verify --verbose --print-certs "Muyu-$VERSION-release.apk"
aapt2 dump badging "Muyu-$VERSION-release.apk"
aapt2 dump permissions "Muyu-$VERSION-release.apk"
sha256sum "Muyu-$VERSION-release.apk"
```

核对包名 `studio.muyu.sub`、版本号、没有 `application-debuggable`、联网调度权限仍在。**release 构建类型和签名身份是两回事。** 0.7.2 及以前使用历史调试证书。要覆盖升级，须核对与旧包签名相同，或有适配目标 Android 版本的有效轮换链；一把无关联的新密钥不能直接替换旧签名。安装包的 SHA-256 校验下载文件，不等于证书指纹。

在测试机安装上版，准备有译文和作品词表的记录，直接覆盖、冷启动，核对续译、校对和导出，再检查手动更新。不要在有未备份数据的用户设备上通过卸载绕过签名不匹配。

## 3. 发布与回查

将变更提交到 `main`，在对应提交创建 `vX.Y.Z` 标签。GitHub Release 只附一个可安装的 `Muyu-X.Y.Z-release.apk`，写明实际修复、签名与旧版升级方式；不要附 debug 或未签名构建冒充安装包。发布后回查 `releases/latest` 的标签、资产名称、大小和摘要，与本地最终文件比对。

参考：[Android 应用签名](https://developer.android.com/studio/publish/app-signing) · [apksigner](https://developer.android.com/tools/apksigner) · [GitHub Release](https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository)。
