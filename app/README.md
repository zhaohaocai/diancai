# 今晚吃什么

一个只管一件事的 App：**今晚在家做饭，做哪四道菜、各多少克、怎么做。**

不是外卖比价，不是餐厅点菜，也不做饮食记录。打开就是一页菜单：主食、荤菜、素菜、汤饮，
每道菜旁边有「换一个」——点它会弹出原因框，打字或说话告诉 AI 为什么不想吃，
AI 只换这一道；底部「AI 随机来一桌」整桌重配，锁住的菜不动。

**联网是主路径**：配了 AI（Base URL + 模型 + Key）后，开屏、换菜、随机一桌都走大模型；
没配或请求失败时自动降级为本地随机，顶栏会亮「离线 · 本地换菜」角标。

## 怎么跑

- Android Studio 打开 `E:\DiYiGe`，选 `app` 配置，直接 Run。
- 命令行：`.\gradlew.bat :app:installDebug`（需要连着手机或模拟器）。
- 只编译不装：`.\gradlew.bat :app:assembleDebug`，产物在 `app/build/outputs/apk/debug/`。
- 跑引擎单测：`.\gradlew.bat :app:testDebugUnitTest`，报告在 `app/build/reports/tests/`。

`minSdk = 37`（Android 17），和开发机一致，因此没有写任何版本兼容分支。
要装到旧手机，把 `app/build.gradle.kts` 里的 `minSdk` 改成 26 即可。

## 推荐是怎么算的

**一、硬约束先过滤**（不满足就不进候选池）

- 忌口：命中食材名或菜名就整道排除；勾了「海鲜」时，带水产品的菜全部排除
- 单餐时长上限（15/30/45/60 分钟）
- 灶具：菜需要的锅你厨房里没有，就不推
- 辣度上限
- 三天内吃过的菜不重复（某一类全被挡住时自动放开，保证有菜可吃）

**二、按餐盘结构组菜**：主食 1 + 荤菜 1 + 素菜 1 + 汤饮 1，不是随机抽三道菜。

**三、打分抽样**（同一位置里挑哪一道）

```
score = 0.32 营养匹配 + 0.22 个人偏好 + 0.14 新鲜度 + 0.10 厨具与时长契合
      + 0.09 少油程度 + 0.08 成本 + 0.05 随机扰动
```

八成在前两名里挑，两成放开到前六名（ε-greedy），避免永远推那五道。

**四、总量校正**：整餐油超一餐上限 25% 时，把最油又没锁的那道换掉；蔬菜不到下限时，
换成量更大、颜色更深的素菜。

## 一餐目标（膳食指南 2022 折算）

| 项目 | 一餐目标 | 折算依据 |
|---|---|---|
| 热量 | 800 千卡（保持） | 2000 千卡 × 40% |
| 谷类 | 100g 生重 | 每天 250g × 40% |
| 蔬菜 | ≥120g（目标 140g） | 每天 300~350g × 40% |
| 深色蔬菜 | 70g | 占蔬菜一半 |
| 动物性食物 | 96g | 每天 160g × 60%（晚餐吃肉多） |
| 油 | 10.8g | 每天 27g × 40% |
| 盐 | 3.5g | 全天 5g，主餐占 3.5g（剩下留给早午餐） |

**为什么肉和盐不按 40%**：把 120~200g 肉摊到三餐，晚餐那顿必然「超标」；盐也是同理，
一日 5g 里大头在晚餐的炒菜里。按 40% 算，每顿饭都会亮红灯，提示就失效了。

界面底部的四个灯（蔬菜 / 蛋白 / 油 / 盐）就是按上表判的：绿=达标，黄=接近上限，红=明显超。

## 菜品库

`app/src/main/assets/` 下四个文件，按餐盘位置分开：

| 文件 | 内容 | 条数 |
|---|---|---|
| `dishes_staple.json` | 主食（米饭、杂粮、面、粥、薯类） | 27 |
| `dishes_protein.json` | 荤菜（鱼虾、鸡鸭、猪牛羊肉、蛋） | 40 |
| `dishes_veg.json` | 素菜（叶菜、菌菇、豆腐、凉菜） | 42 |
| `dishes_soup.json` | 汤饮（清汤、羹、奶） | 21 |

字段（AI 生成时也用同一套）：

```json
{
  "id": "p01", "name": "清蒸鲈鱼", "slot": "protein", "cuisine": "粤菜",
  "ingredients": [{"name": "鲈鱼", "grams": 160, "group": "水产"},
                  {"name": "姜", "grams": 6, "group": "调味"}],
  "kcal": 230, "protein": 38, "fat": 7, "carb": 2, "fiber": 0,
  "oil_g": 3, "salt_g": 1.5, "cook_minutes": 15, "difficulty": 1,
  "utensils": ["蒸锅"], "method": "清蒸",
  "steps": ["鱼两面划刀，抹一点盐，铺姜片", "水开后蒸 8 分钟，倒掉汤水，淋豉油撒葱丝"],
  "tags": ["清淡", "高蛋白"], "emoji": "🐟", "cost_yuan": 18, "spicy": 0
}
```

- `group` 只能取：谷薯 / 蔬菜 / 深色蔬菜 / 菌藻 / 水产 / 畜禽肉 / 蛋类 / 大豆 / 奶类 / 坚果 / 水果 / 调味。
  四个体检指标全靠它分类汇总，写错类别这一项就统计不到。
- `oil_g`、`salt_g` 按「做法」给，不按食材给：蒸/白灼 2~5g，快炒 8~12g，红烧 12~16g，油炸 20g+。
- 克数按**可食部**估算，热量和蛋白质按《中国食物成分表》第 6 版折算，误差约 ±15%。

## AI 点菜与换菜（联网主路径）

设置页填 `Base URL`、`模型名`、`API Key`，走 OpenAI 兼容的 `/chat/completions`。
Key 只存在本机 SharedPreferences，请求里只有菜品和偏好，不带任何个人信息。

三条 AI 链路，全部「模型出候选、本地硬校验、不过就重试一次、再不过就降级」：

1. **开屏配菜**：本地桌先上（不等网络），AI 成功就把整桌换成 AI 配的；失败保持本地桌。
2. **换一个**：弹窗里填原因（打字、快捷词或**语音输入**），把「整桌菜 + 被拒的菜 + 原因 +
   你的硬条件」发给模型，只换这一道。校验会挡住：位置不对、和原来同名、和桌上重复、
   违反忌口/灶具/时长/辣度、油盐超标。
3. **AI 随机来一桌**：整桌重配，锁住的菜写进提示词要求原样保留。

语音输入用系统自带 `SpeechRecognizer`（首次用会弹麦克风权限框），部分模拟器没有
语音识别服务，这时麦克风按钮会提示不可用，打字不受影响。

本地校验规则（`AiMealValidator`）：菜名 2~12 字、热量 120~900 千卡、油 ≤18g、盐 ≤5g、
食材 ≤8 种、时长 5~90 分钟、必须有步骤；换菜另加位置/重名/硬条件检查。
**没配 AI 时一切照旧**，只是换菜和随机走本地随机。

## 已知限制

- 只有 Android 17 能装（`minSdk = 37`）。
- 横竖屏切换会重新抽一桌，锁定的菜不保留（没做状态保存）。
- 没有记录页和周报：只在本地留一份「最近吃过」的 id + 时间，7 天过期，用来保证三天内不重样。
- 营养是估算，用于配餐比例判断，不能当营养表，也不构成医疗建议。
- 菜谱的克数、油盐是人工按家常做法估的，个别菜偏咸偏油，可以在 JSON 里直接改。

## 代码地图

```
app/src/main/java/com/example/diyi/
  model/    Dish.kt（菜品与餐盘模型）  UserPrefs.kt（偏好、灶具、目标）
  data/     DishParser.kt（org.json 解析）  DishLibrary.kt（assets 读取）
            PrefsStore.kt（SharedPreferences + filesDir）
  domain/   Nutrition.kt（一餐目标）  MealComposer.kt（配餐与打分）
            MealEvaluator.kt（体检与推荐理由）  AiHttp.kt（唯一网络层）
            AiMealService.kt（整桌配菜 + 理由换菜）  AiMealValidator.kt（本地硬校验）
            AiDishService.kt（「我的菜」单道生成）
  ui/       MealApp.kt  TodayScreen.kt（菜单一页）  SwapDialog.kt（理由 + 语音）
            DishDetailSheet.kt  SettingsScreen.kt  MyDishesScreen.kt
            AppState.kt  Components.kt
app/src/test/java/com/example/diyi/
            MealEngineTest.kt（10 个引擎单测）  AiMealValidatorTest.kt（12 个校验单测）
```

除模板自带的 Compose 外**没有任何第三方依赖**：JSON 用 `org.json`，存储用
`SharedPreferences`，网络用 `HttpURLConnection`，语音用系统 `SpeechRecognizer`，
图标用字符和 emoji，导航用 `when(route)`。所以 Android Studio 断网也能编译。
