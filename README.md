# web-front

This template should help get you started developing with Vue 3 in Vite.

## Recommended IDE Setup

[VS Code](https://code.visualstudio.com/) + [Vue (Official)](https://marketplace.visualstudio.com/items?itemName=Vue.volar) (and disable Vetur).

## Recommended Browser Setup

- Chromium-based browsers (Chrome, Edge, Brave, etc.):
  - [Vue.js devtools](https://chromewebstore.google.com/detail/vuejs-devtools/nhdogjmejiglipccpnnnanhbledajbpd)
  - [Turn on Custom Object Formatter in Chrome DevTools](http://bit.ly/object-formatters)
- Firefox:
  - [Vue.js devtools](https://addons.mozilla.org/en-US/firefox/addon/vue-js-devtools/)
  - [Turn on Custom Object Formatter in Firefox DevTools](https://fxdx.dev/firefox-devtools-custom-object-formatters/)

## Customize configuration

See [Vite Configuration Reference](https://vite.dev/config/).

## Project Setup

```sh
npm install
```

### Compile and Hot-Reload for Development

```sh
npm run dev
```

### Compile and Minify for Production

```sh
npm run build
```

## API configuration

可共享的后端源码、数据库脚本、三类识读返回示例和识读服务源码已放在 `integration-delivery/`。
新电脑拉取项目后，先安装 Node.js 24、JDK 21 或更新版本和 PowerShell 7，再运行 `npm ci`。
Windows 联调使用 `pwsh -NoProfile -File ./Start-Integration.ps1`。首次运行会下载 MySQL 8，
安装 Maven 依赖并在用户本地目录创建数据库。识读使用交付示例回放；真实模型服务源码在
`integration-delivery/model-service/`，需要单独配置密钥并启动，其调用可能产生费用。
本地数据库、账号密钥、上传图片及依赖目录均由启动过程生成。

Windows 本地联调可在前端目录运行 `pwsh -NoProfile -File ./Start-Integration.ps1`。
脚本优先使用本机已解压的 MySQL 8.0.36，找不到时下载 MySQL 8.0.44；Elasticsearch 7.17.15 为可选本机依赖，Maven 已随项目附带。
首次会初始化独立的 MySQL 数据目录，后续复用。启动完成后输出地址和日志目录。
后端源码改动后加 `-RebuildBackend` 重新构建并重启联调实例。

一键启动也会启动 Neo4j，从当前的联调 MySQL 导入图谱，并检查前端代理能否查询作品子图。
每次运行会重新导入数据，首次启动需要下载 Maven 依赖。Neo4j 的 Bolt 端口为
`127.0.0.1:17687`，启动和导入日志为 `neo4j.log`、`neo4j.err`。
Web 使用独立 MySQL 端口 `13307` 和既有 Web 数据目录，Elasticsearch 使用 `19200`。
Spring Boot 从本项目的 `integration-delivery/backend` 复制到本地 Web 运行目录后构建。
识读默认由 `18082` 回放交付包 `02-api` 的响应。指定品类返回对应样例，自动品类回放返回未知。

本地联调默认由 Vite 将 `/api`、`/uploads` 和后端的 `/login/` 样图路径转发到
`http://127.0.0.1:18081`。如需连接其他后端地址，在前端 `.env.local` 设置 `VITE_BACKEND_TARGET` 后重启 Vite。
部署静态构建时，由静态站点的反向代理转发这三类路径。

Copy `.env.example` to `.env.local` when connecting a backend. The shared Axios instance is in
`src/api/request.js`; it handles the API base URL, timeout, bearer token, cancellation, common
HTTP errors, and expired-session notifications. Page code should import `request` instead of
creating additional Axios instances.

## Quality checks

```sh
npm run lint:check
npm run test:unit
npm run test:e2e
npm run check
```

`npm run check` runs non-mutating lint checks, Vitest unit/component tests, the production build,
and Playwright end-to-end tests in sequence. On this Windows workspace Playwright uses the installed
Microsoft Edge channel, so it does not require a separate browser download.

### Lint with [ESLint](https://eslint.org/)

```sh
npm run lint
```
