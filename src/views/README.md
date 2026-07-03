# views 页面目录说明

`src/views` 按顶级业务页面分目录管理。路由地址保持不变，页面组件只在目录结构上做了归类，方便后续继续拆分“附页”、局部面板或子组件。

| 路由 | 页面目录 | 入口文件 | 说明 |
| --- | --- | --- | --- |
| `/login` | `login` | `LoginView.vue` | 登录 / 注册入口 |
| `/home` | `home` | `HomeView.vue` | 首页与精选作品入口 |
| `/ai-generate` | `ai-generate` | `AIGenerateView.vue` | AI 图案生成工作台 |
| `/gallery` | `gallery` | `GalleryView.vue` | 作品广场、筛选与作品入口 |
| `/knowledge` | `knowledge` | `KnowledgeView.vue` | 知识库、文章列表与术语内容 |
| `/profile` | `profile` | `ProfileView.vue` | 个人中心、作品 / 收藏 / 生成历史 |
| `/work/:id` | `work-detail` | `WorkDetailView.vue` | 协同设计详情页、多图层画布 |

如果某个页面后续继续增大，建议在对应页面目录下新增：

- `components/`：仅服务当前页面的局部组件。
- `composables/`：仅服务当前页面的交互逻辑。
- `mock/`：当前页面临时演示数据。
- `assets/`：当前页面专用静态资源。
