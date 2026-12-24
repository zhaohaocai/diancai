# 今晚点菜（V2）

V1「今晚吃什么」的下一版，独立工程、独立包名，可以装在同一个手机上互不影响。

V1 是按膳食指南算配餐，这一版换成点菜软件：**一本带照片的菜单，点什么进购物单，最后照着单子去买菜。**

---

## 一、四个页面

### 1. 菜单首页

- 顶部标题「今晚点菜」+ 一行说明「28 道家常菜 · 点好了照着买菜」。
- 分类胶囊：全部 / 主食 / 荤菜 / 素菜 / 汤饮，选中填主色，未选中白底。
- 双列大图卡片：4:3 菜品照片（淡入）、菜名、两个属性标签 + 用时、右下角价格。
- 底部常驻购物条：数量圆点 + 已选几道 + 合计金额 + 「去购物单」。空车时保持实心，只把数字和按钮压暗，不会透出后面的图。

### 2. 菜品详情

- 顶部通栏大图，返回按钮是半透明圆浮在左上角。
- 内容区上移 24dp 盖住图底，形成层次。
- 菜名 + 价格 + 标签 + 一句话介绍。
- 「需要这些」：食材和用量，0.5dp 细线分隔。
- 「做法」：编号步骤。
- 底部固定条：单价 + 「+ 加入购物单」；已经加过就变成 `− 1 +` 数量加减。

### 3. 购物单（只有菜和钱）

- 每行：缩略图 + 菜名 + 单价 + 数量加减 + 删除。
- 底部合计「共 3 道菜 / ¥35」+ 清空 + 继续点菜。
- **不放食材、不放推荐、不放优惠**，右上角只有一个次要入口「所需食材 ›」。

### 4. 所需食材（从购物单二级进入）

- 把已点菜的食材按名字合并；单位一致直接给总数（两道菜各要 2 个番茄 → **5 个**），单位不同才写成「1 条 + 300g」。
- 买一样勾一样，勾过保留勾选框，文字柔和变淡，不使用删除线；顶部「已买 3 / 5」。
- 「清水 / 开水 / 水淀粉」这类不用买的自动过滤。
- 勾选状态和购物单一起存在本地，杀掉 App 重开还在。

---

## 二、构建与安装

```powershell
& "E:\DiYiGe-v2\gradlew.bat" -p E:\DiYiGe-v2 :app:assembleDebug :app:testDebugUnitTest
```

- APK：`app\build\outputs\apk\debug\app-debug.apk`（约 30MB，其中 1.4MB 是 28 张菜品照）
- 装到手机：`adb install -r app-debug.apk`
- `minSdk = targetSdk = compileSdk = 37`，Android 17 可直接装；V1 与本版可同装。

### 优化构建与性能验证

Debug 适合开发，但不适合判断发布后的顺滑度。项目另有不用于正式发布的 `benchmark` 构建：继承 Release 优化，允许 adb 性能采样，并使用本地 debug 密钥签名。

```powershell
& "E:\DiYiGe-v2\gradlew.bat" -p E:\DiYiGe-v2 :app:assembleBenchmark
& "E:\DiYiGe-v2\performance\Measure-Smoothness.ps1" -Variant benchmark -Runs 3 -Install
```

- Benchmark APK：`app\build\outputs\apk\benchmark\app-benchmark.apk`。
- 同一脚本也支持 `-Variant debug`，便于在固定真机、固定滑动动作下做公平对比。
- 本次真机结果：Debug 冷启动中位数 551ms、卡顿率 14.30%；Benchmark 为 158ms、0.05%。
- 完整数据与限制见 `performance/顺滑度对照报告.md`。
- Release 使用标准全程序 R8 优化；不要再把优化范围单独限制在 Kotlin/AndroidX 库，否则可能因包私有类跨包访问而在启动时闪退。

---

## 三、技术选型

| 项 | 选择 | 原因 |
|---|---|---|
| 语言 / UI | Kotlin + Jetpack Compose | 和 V1 一致，不引入学习成本 |
| 依赖 | **零第三方运行时依赖** | 只用 `org.json`、`SharedPreferences`、`BitmapFactory` |
| 图片加载 | 自己写的 `DishImageCache`：`LruCache` 10MB + RGB_565 降采样 + 220ms 淡入 | 不引 Coil/Glide 也能不卡 |
| 持久化 | `SharedPreferences("cart_v2")`，键 `qty` / `bought` | 购物单和勾选状态都要活过进程重启 |
| 数据 | `assets/menu_dishes.json`，28 道菜 | 改菜不用改代码 |
| 测试 | JVM 单测 12 个（解析 / 金额 / 合并 / 数量边界） | 逻辑层全是纯函数，好测 |

---

## 四、代码结构

```
com/example/diyi2/
  MainActivity.kt
  model/MenuDish.kt          MenuDish / Ingredient / Category
  data/MenuRepository.kt     读 assets JSON，脏数据逐条跳过
  data/CartStore.kt          购物单持久化
  domain/Cart.kt             数量、合计、食材合并（纯函数，可单测）
  ui/AppState.kt             页面路由 + 购物单状态
  ui/MenuScreen.kt           首页网格 + 分类胶囊 + 底部购物条
  ui/DishDetailScreen.kt     详情页
  ui/CartScreen.kt           购物单
  ui/IngredientScreen.kt     所需食材
  ui/DianCaiApp.kt           路由 + 返回键 + Snackbar
  ui/components/DishImage.kt 图片加载与缓存
  ui/components/Pieces.kt    价格、标签、加减器、按压缩放、顶栏
  ui/theme/                  颜色、字号、主题
```

---

## 五、加一道菜

在 `assets/menu_dishes.json` 的 `dishes` 里加一条，图片丢进 `assets/dishes/`：

```json
{
  "id": "p10",
  "name": "糖醋里脊",
  "category": "protein",
  "price": 36,
  "image": "dishes/p10.jpg",
  "intro": "外壳脆，里头嫩，酸甜挂得住。",
  "tags": ["酸甜", "下饭"],
  "cookMinutes": 25,
  "ingredients": [{"name": "里脊肉", "amount": "400g"}],
  "steps": ["切条腌制", "裹糊炸两遍", "调糖醋汁翻匀"]
}
```

`category` 支持 `staple / protein / veg / soup` 或中文「主食 / 荤菜 / 素菜 / 汤饮」。

---

## 六、界面为什么这样排

这一版刻意只用了下面这些已经被验证过的通用做法，没有花活：

1. **大图优先**：图片占卡片 2/3，文字只做注解 —— 点外卖的点开率几乎全由首图决定。
2. **单一主色**：只用一个番茄红，且只出现在价格、主按钮、选中态三处，其余全交给灰阶。
3. **三档字阶**：24 / 16 / 12，标题、正文、辅助；不再加第四档。
4. **价格排版**：`¥` 小一号、数字大一号加粗，等宽字形，数量变化时不跳。
5. **底部悬浮条**：把「已选几样、多少钱」和主按钮钉在拇指区，随时可结。
6. **沉浸式详情**：大图顶到状态栏 + 内容卡圆角上盖，返回按钮浮在图上是半透明白圆。
7. **微交互**：按下缩到 0.97、图片淡入、勾选后文字柔和变淡 —— 只做这三个，做多了反而廉价。
8. **留白与细线**：卡片之间 12dp、页边 16dp、分隔线 0.5dp，靠留白分层而不是阴影。

---

## 七、已知取舍

- 菜品照是 AI 生成的统一风格示意图，不是这道菜在自家锅里做出来的样子。
- 价格按福州市面家常食材估的，只作参考。
- V1 的语音输入、AI 配桌、营养四灯没有搬过来；要的话可以再叠。
- 购物单里的数量上限 99，减到 0 整行消失。
