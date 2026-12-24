# update 通道

应用内更新检测读取本分支的 `update.json`，备用路径是 `version.json`（内容相同）。

- 仓库：`ZYouXPro/ReTrackr`
- 当前版本：`2.0.0`（versionCode 200）

`update.json` 由 `.github/workflows/update-branch.yml` 在发布 tag 时自动覆盖，一般不需要手改。
