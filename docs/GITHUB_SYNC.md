# 宝宝智听 GitHub 同步说明

目标：把 `H:\AI\Codex\baby-cry-reason-apk` 作为一个独立 GitHub 仓库分享。

注意：`H:\AI\Codex` 上级目录本身已经是一个 Git 仓库。请只在 `baby-cry-reason-apk` 目录内执行下面命令，不要在 `H:\AI\Codex` 根目录执行发布命令。

## 1. 在 GitHub 创建空仓库

在 GitHub 新建一个仓库，例如：

`baby-zhiting-apk`

建议设置：

- Visibility：按需要选择 Public 或 Private。
- 不勾选 Add a README file。
- 不勾选 Add .gitignore。
- 不勾选 Choose a license，除非你已经确定开源许可证。

创建后，GitHub 会给你一个仓库地址，形如：

`https://github.com/你的用户名/baby-zhiting-apk.git`

## 2. 初始化本地仓库

打开 PowerShell，执行：

```powershell
cd H:\AI\Codex\baby-cry-reason-apk
git init
git branch -M main
git status
```

确认 `git status` 中不会出现 `app/build/`、`build/`、`.gradle/` 等构建缓存。如果出现，先检查 `.gitignore` 是否存在。

## 3. 提交代码

```powershell
git add .
git commit -m "Initial宝宝智听 APK project"
```

如果 Git 提示没有配置用户名和邮箱，先执行：

```powershell
git config --global user.name "你的名字"
git config --global user.email "你的邮箱"
```

然后重新执行 commit。

## 4. 关联 GitHub 远程仓库

把下面地址替换成你的真实 GitHub 仓库地址：

```powershell
git remote add origin https://github.com/你的用户名/baby-zhiting-apk.git
git remote -v
```

## 5. 推送到 GitHub

```powershell
git push -u origin main
```

首次推送可能需要浏览器登录 GitHub，或输入 Personal Access Token。

## 6. 后续更新同步

每次改完代码后：

```powershell
cd H:\AI\Codex\baby-cry-reason-apk
git status
git add .
git commit -m "描述本次修改"
git push
```

## 7. APK 是否上传

默认 `.gitignore` 会排除 `app/build/`，所以 Debug APK 不会上传到源码仓库。

如果你想分享 APK，推荐使用 GitHub Releases：

1. 在 GitHub 仓库页面点击 Releases。
2. 点击 Draft a new release。
3. Tag 填写 `v0.1.0`。
4. 上传本地 APK：

   `H:\AI\Codex\baby-cry-reason-apk\app\build\outputs\apk\debug\app-debug.apk`

5. 发布 Release。

这样源码仓库保持干净，APK 可以单独下载。

## 8. 当前项目说明

当前 APK 已完成本地功能基线和界面改版，但真实婴儿哭声数据下载与训练仍待联网审批恢复。发布 GitHub 时建议保留：

- `README.md`
- `docs/PRD.md`
- `docs/DATA_STATUS.md`
- `docs/GITHUB_SYNC.md`

这些文档能让别人知道项目状态和模型限制，避免误解为已经完成真实数据训练。

