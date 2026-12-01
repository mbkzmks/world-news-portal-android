# アプリケーション仕様書（World News Portal Android）

- **アプリ名:** 海外ニュース ポップコーン（プロジェクト名: `WorldNewsPortal`）
- **Application ID / Package:** `jp.aipopcorn.worldnewsportal`
- **連携データソース:** `https://worldnewsportal.aipopcorn.jp/data/news.json`
- **Web版参照元:** `https://worldnewsportal.aipopcorn.jp/`
- **最終更新日:** 2026-12-01

---

## 第1章：アプリ概要・コンセプト

### 1.1 プロダクト概要

| 項目 | 仕様 | 参照ファイル |
|---|---|---|
| アプリ表示名 | 海外ニュース ポップコーン | `app/src/main/res/values/strings.xml` |
| 対象プラットフォーム | Android（Single Activity / Jetpack Compose） | `app/src/main/AndroidManifest.xml` |
| `minSdk` | API 26（Android 8.0 Oreo） | `app/build.gradle.kts` |
| `compileSdk` | API 36.1（Android 16 minor 1） | `app/build.gradle.kts` |
| `targetSdk` | API 36（Android 16） | `app/build.gradle.kts` |
| 現行バージョン | `versionCode = 1` / `versionName = "1.0.0"` | `app/build.gradle.kts` |
| Java / Kotlin ターゲット | Java 17 バイトコード / Kotlin 2.2.10（AGP 9.0 Built-in Kotlin） | `app/build.gradle.kts`, `gradle/libs.versions.toml` |

#### 開発コンセプト
Web版「海外ニュースポータル ポップコーン（*世界のいまを、ひとつまみ。*）」が提供する **「世界7地域の最新ニュースを日本語で素早く俯瞰できるエディトリアル・ポータル体験」** をベースとし、Android ネイティブの強み（Material 3・オフラインファーストキャッシュ・ブックマーク永続化・記事リーダーボトムシート・Chrome Custom Tabs・Android 12+ SplashScreen API）に最適化したニュースクライアントです。

### 1.2 ターゲットユーザーと主要ユースケース

- **ターゲットユーザー:** 海外の政治・経済・テクノロジー動向を日本語の見出しと要約で効率よく把握したいビジネスパーソン・学習者・ニュース読者。
- **主要ユースケース:**
  1. **隙間時間の斜め読み:** 7地域タブ（アメリカ・EU・中国・東南アジア・インド・中東・南米）とキーワード検索で関心領域の記事を素早く抽出する。
  2. **アプリ内リーダーでの要約確認:** 記事カードをタップして `ModalBottomSheet` を開き、日本語タイトル全文と翻訳要約を快適に読んだうえで、必要に応じて元記事（Chrome Custom Tabs）やOS共有シートへ遷移する。
  3. **オフライン環境での閲覧:** 通勤・移動中などのオフライン（機内モード）環境でも、Room DB に保持した記事一覧・ブックマーク一覧および Coil 3 ディスクキャッシュの画像をエラー画面で遮断せず閲覧できる。
  4. **ブックマーク（あとで読む）とストレージ管理:** 気になる記事を保存し、元配信（`news.json`）から入れ替わった後もローカルDBに保護・保持する。設定画面から画像キャッシュ容量と未ブックマーク記事キャッシュを安全に整理できる。

---

## 第2章：技術スタック・アーキテクチャ設計

### 2.1 採用技術一覧

バージョンはすべて `gradle/libs.versions.toml`（Version Catalog）で一元管理しています。

| 領域 | 採用技術・ライブラリ | 現行バージョン | 選定理由・方針 |
|---|---|---|---|
| 言語 | Kotlin（100% Kotlin） | `2.2.10`（AGP 9.0 Built-in） | Null安全性・Coroutines/Flow・Composeとの親和性。Javaコードは一切使用しない。 |
| ビルドシステム | Gradle + AGP (`build.gradle.kts` + `libs.versions.toml`) | Gradle `9.3.1` / AGP `9.0.0` | AGP 9.0 の Built-in Kotlin を採用（`kotlin-android` プラグイン不要）。JVM 21 でビルド実行。 |
| UI フレームワーク | Jetpack Compose + Material 3（Compose BOM）+ `activity-compose` + `core-ktx` | BOM `2025.10.01`（M3 `1.4.0`） / `activity-compose` `1.10.1` / `core-ktx` `1.16.0` | 宣言的UI・Edge-to-Edge・ステートレス分離・`@Preview` 駆動開発。 |
| 画面遷移 | Type-Safe Navigation Compose | `2.9.6` | `@Serializable` オブジェクトによる型安全なルート定義（`NewsFeedDestination` / `BookmarksDestination` / `SettingsDestination`）。 |
| 状態管理 | AndroidX Lifecycle ViewModel + Kotlin `StateFlow` | `2.9.4` | `collectAsStateWithLifecycle()` と `LifecycleEventEffect` によるライフサイクル安全な購読。 |
| DI | Koin（`koin-android`, `koin-androidx-compose`） | `4.1.1` | 軽量・アノテーション処理不要でビルド高速（Hilt/Dagger は不採用）。 |
| HTTP通信 | Ktor Client（`ktor-client-core`, `ktor-client-okhttp`, `content-negotiation`, `ktor-serialization-kotlinx-json`） | `3.3.3` | Kotlin マルチプラットフォーム対応のモダンな Coroutine ベース通信。JSON取得と画像取得で基盤を統一。 |
| シリアライズ | `kotlinx.serialization`（`kotlinx-serialization-json`） | `1.9.0` | リフレクションレス・コンパイル時コード生成。`ignoreUnknownKeys = true` によるスキーマ変更耐性。 |
| ローカルDB | Jetpack Room（`room-runtime`, `room-ktx`, `room-compiler`）+ KSP | Room `2.8.5` / KSP `2.3.6` | SSOT 実現のための SQLite `Flow` 監視・`@Transaction` 制御。KSP 2 を採用し `kapt` を完全排除。 |
| 画像表示・キャッシュ | Coil 3（`coil-compose`, `coil-network-ktor3`） | `3.3.0` | Compose ネイティブ対応の `AsyncImage` と Ktor 3 ネットワーク統合、明示的メモリ/ディスクキャッシュ制御。 |
| 外部記事閲覧 | AndroidX Browser（`CustomTabsIntent`） | `1.9.0` | アプリの文脈を保ったまま高速に元記事ページを閲覧（非対応環境向け `ACTION_VIEW` フォールバック付き）。 |
| 起動画面 | AndroidX Core SplashScreen | `1.2.0` | Android 12+ 標準 SplashScreen API への準拠と、初期DBチェック完了までのチラつき防止。 |
| 単体テスト | JUnit 4 + Robolectric + AndroidX Test + `kotlinx-coroutines-test` | JUnit `4.13.2` / Robolectric `4.16.1` / Test `1.3.0` / CoroutinesTest `1.10.2` | エミュレータ不要の高速 JVM テストおよび Room インメモリDB検証。 |
| CI/CD | GitHub Actions（`ubuntu-latest`, Temurin JDK 21） | `.github/workflows/android-ci.yml` | PR / `main` push ごとの自動テスト・APK生成・アーティファクト保存。 |

### 2.2 禁止技術（レガシー排除ポリシー）

`AGENTS.md` に基づき、以下の技術・実装パターンをプロジェクト全体で禁止しています。

| 禁止対象 | 代替方針 |
|---|---|
| Java ソースコード（`*.java`） | 100% Kotlin で実装 |
| XML レイアウト（`res/layout/*.xml`）、`ViewBinding`、`DataBinding` | Jetpack Compose で構築（※Adaptive Icon・Splash 等のベクター/テーマリソースXMLのみ許可） |
| `Fragment` | Single Activity（`MainActivity`）＋ Type-Safe Navigation Compose |
| `LiveData` / `MutableLiveData` | Kotlin `StateFlow` / `Flow` ＋ `collectAsStateWithLifecycle()` |
| `RxJava` | Kotlin Coroutines / `Flow` |
| `kapt` | KSP（`com.google.devtools.ksp`） |
| `Gson` / `Retrofit` | `kotlinx.serialization` / Ktor Client（OkHttp エンジン） |
| Hilt / Dagger | Koin |
| Composable 内での直接API通信・ビジネスロジック記述 | `Route`（ViewModel接続）と `Screen`（純粋UI）を厳格に分離し、集計・フィルタ・日時変換・DB/通信処理はすべて ViewModel / Repository に集約 |

### 2.3 アーキテクチャ構成図（SSOT & UDF）

UI は常に **Room の `Flow` のみを単一情報源（Single Source of Truth: SSOT）** として監視します。Ktor によるリモート取得は Room DB への同期（書き込み）のみを行い、UI へ直接レスポンスを返しません。

```mermaid
flowchart TB
    subgraph UI["UI Layer (Jetpack Compose / UDF)"]
        MA["MainActivity (SplashScreen / Edge-to-Edge / NavHost)"]
        NFR["NewsFeedRoute (News & Bookmarks / CustomTabs / Share)"]
        NFS["NewsFeedScreen (Stateless UI + Previews)"]
        ADS["ArticleDetailSheet (ModalBottomSheet)"]
        SR["SettingsRoute (ON_RESUME / koinViewModel)"]
        SS["SettingsScreen (Stateless UI + Previews)"]
        NFVM["NewsFeedViewModel (Activity-scoped StateFlow NewsUiState)"]
        SVM["SettingsViewModel (StateFlow SettingsUiState)"]
    end

    subgraph Data["Data Layer (SSOT & Cache)"]
        NR["DefaultNewsRepository (implements NewsRepository)"]
        ICR["CoilImageCacheRepository (implements ImageCacheRepository)"]
        API["KtorNewsApiService (GET news.json)"]
        DAO["NewsDao (Room Flow / Transaction)"]
        DB[("AppDatabase (SQLite: articles / bookmarks / feed_metadata)")]
        COIL["SingletonImageLoader (Coil 3 + KtorNetworkFetcherFactory)"]
        DC[("DiskCache (cacheDir/image_cache, 150MB)")]
        MC[("MemoryCache (25% RAM)")]
    end

    REMOTE["Remote News API (worldnewsportal.aipopcorn.jp/data/news.json)"]
    IMG_SRV["External Image & Favicon Servers"]

    MA -- "isInitialLocalCheckComplete / shared VM" --> NFVM
    MA --> NFR
    MA --> SR
    NFR --> NFVM
    NFR --> NFS
    NFS --> ADS
    SR --> SVM
    SR --> SS

    NFVM -- "observeNewsFeed / observeBookmarkedArticles (Flow)" --> NR
    NFVM -- "syncNewsFeed / toggleBookmark (suspend)" --> NR
    SVM -- "observeTotalArticleCount / observeBookmarkedArticleCount (Flow)" --> NR
    SVM -- "clearUnbookmarkedArticles (suspend)" --> NR
    SVM -- "getCacheInfo / clearCache (Dispatchers.IO)" --> ICR

    NR -- "fetchNewsFeed (Ktor OkHttp)" --> API
    API -- "HTTPS GET" --> REMOTE
    NR -- "syncFeed / toggleBookmark / deleteUnbookmarkedArticles" --> DAO
    DAO <--> DB

    NFS -- "AsyncImage (fixed URL cacheKey)" --> COIL
    ADS -- "AsyncImage (fixed URL cacheKey)" --> COIL
    COIL -- "HTTPS GET (Ktor OkHttp)" --> IMG_SRV
    COIL <--> MC
    COIL <--> DC
    ICR -- "size / maxSize / clear" --> COIL
```

### 2.4 パッケージ・ディレクトリ構成

```text
.
├── .github/workflows/
│   ├── android-ci.yml                          # GitHub Actions CI（テスト・Debug APK・仕様書同期チェック）
│   └── release-aab.yml                         # タグトリガー署名済みリリース AAB 自動ビルド＆Draft Release 作成
├── AGENTS.md                                   # 開発ルール・制約指示書
├── docs/
│   ├── RELEASE_GUIDE.md                        # リリース運用ガイド（鍵作成・Secrets・タグ公開・実機検証）
│   └── SPECIFICATION.md                        # 本アプリケーション仕様書
├── scripts/
│   ├── hooks/
│   │   └── pre-commit                          # 仕様書同期チェック用 Git pre-commit フック本体（POSIX sh）
│   └── setup-hooks.sh                          # Git pre-commit フック導入・再設定スクリプト
├── gradle/
│   ├── gradle-daemon-jvm.properties            # Gradle Daemon JVM 21 指定
│   └── libs.versions.toml                      # Version Catalog（全依存関係定義）
├── build.gradle.kts                            # ルートプラグイン宣言
├── keystore.properties.example                 # リリース署名設定テンプレート（実ファイルは .gitignore 除外）
├── settings.gradle.kts                         # モジュール・リポジトリ設定
└── app/
    ├── build.gradle.kts                        # アプリモジュール設定・KSP・R8/署名・依存関係
    ├── proguard-rules.pro                      # R8 Full Mode 向けライブラリ別 ProGuard ルール
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml             # INTERNET権限・Application・Splashテーマ
        │   ├── res/
        │   │   ├── drawable/                   # Adaptive Icon (bg/fg/monochrome) & Splash Icon
        │   │   ├── mipmap-anydpi/              # ic_launcher.xml / ic_launcher_round.xml
        │   │   ├── values/                     # strings.xml / colors.xml / themes.xml
        │   │   └── values-night/               # ダークモード用 colors.xml / themes.xml
        │   └── java/jp/aipopcorn/worldnewsportal/
        │       ├── WorldNewsApplication.kt     # Koin 初期化 + SingletonImageLoader.Factory
        │       ├── MainActivity.kt             # SplashScreen + Edge-to-Edge + Type-Safe NavHost
        │       ├── data/
        │       │   ├── api/
        │       │   │   └── NewsApiService.kt   # Ktor 通信インターフェース＆実装
        │       │   ├── di/
        │       │   │   └── DataModule.kt       # Koin DI (Json/Ktor/Room/DAO/Repository)
        │       │   ├── local/
        │       │   │   ├── AppDatabase.kt      # RoomDatabase 定義
        │       │   │   ├── ArticleEntity.kt    # Entity 3種 + ArticleWithBookmark
        │       │   │   └── NewsDao.kt          # Flow クエリ・@Transaction 同期/削除
        │       │   ├── model/
        │       │   │   ├── NewsModels.kt       # @Serializable JSON DTO
        │       │   │   └── CachedNewsModels.kt # Repository 公開ドメインモデル
        │       │   └── repository/
        │       │       ├── NewsRepository.kt   # SSOT ニュース・ブックマーク管理
        │       │       └── ImageCacheRepository.kt # Coil 3 キャッシュ計測・削除・MB整形
        │       └── ui/
        │           ├── feed/
        │           │   ├── FeedModule.kt       # Koin DI (NewsFeedViewModel)
        │           │   ├── NewsUiState.kt      # sealed interface NewsUiState & UI Model
        │           │   ├── NewsFeedViewModel.kt # Room Flow + フィルタ/検索/選択記事統合
        │           │   ├── NewsFeedRoute.kt    # ViewModel・CustomTabs・OS共有の橋渡し
        │           │   ├── NewsFeedScreen.kt   # 一覧＆ブックマーク純粋UI + Previews
        │           │   └── ArticleDetailSheet.kt # 記事リーダー ModalBottomSheet + Previews
        │           ├── settings/
        │           │   ├── SettingsModule.kt   # Koin DI (SettingsViewModel)
        │           │   ├── SettingsUiState.kt  # 画像・記事キャッシュ状態
        │           │   ├── SettingsViewModel.kt # Coil状態 + Room件数Flowのcombine統合
        │           │   ├── SettingsRoute.kt    # ON_RESUME 再計測 + ViewModel 接続
        │           │   └── SettingsScreen.kt   # 設定純粋UI + 確認ダイアログ + Previews
        │           └── theme/
        │               ├── Color.kt            # Web版抽出パレット & 7地域バッジ色
        │               ├── Type.kt             # エディトリアルタイポグラフィ定義
        │               ├── Theme.kt            # Light/Dark テーマ（Dynamic Color 無効）
        │               ├── AppIcons.kt         # 100% Kotlin ImageVector アイコン群
        │               ├── PopcornNavigationBar.kt # 共通3タブ Bottom NavigationBar
        │               └── LauncherIconPreview.kt  # マスク形状別アイコン＆スプラッシュ確認Preview
        └── test/java/jp/aipopcorn/worldnewsportal/
            ├── data/local/NewsDaoDeletionTest.kt           # Robolectric + Room インメモリDBテスト
            ├── data/model/NewsModelsTest.kt                # JSONデシリアライズ＆未知キー無視テスト
            ├── data/repository/DefaultNewsRepositoryTest.kt # SSOT同期・ブックマーク保護テスト
            ├── data/repository/ImageCacheSizeFormatterTest.kt # MB表記・SettingsUiStateテスト
            └── ui/feed/NewsFeedMapperTest.kt               # 地域・相対時間・オフライン状態遷移テスト
```

---

## 第3章：データ設計・外部API連携仕様

### 3.1 外部データソース仕様

| 項目 | 仕様 | 実装箇所 |
|---|---|---|
| エンドポイント URL | `https://worldnewsportal.aipopcorn.jp/data/news.json` | `NewsApiService.NEWS_FEED_URL` |
| HTTP メソッド / Content-Type | `GET` / `application/json` | `KtorNewsApiService.fetchNewsFeed()` |
| タイムアウト設定 | Connect `15秒` / Read `15秒`（OkHttp エンジン） | `DataModule.kt` |
| レスポンスステータス検証 | `expectSuccess = true`（非2xxは例外送出） | `DataModule.kt` |
| JSON デシリアライズ耐性 | `Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }` | `DataModule.kt` (`createNewsJson()`) |
| エラーハンドリング | `DefaultNewsRepository.syncNewsFeed()` で `CancellationException` を再送出し、その他例外を `Result.failure(e)` として返却。既存キャッシュは一切破壊しない。 | `NewsRepository.kt` |

#### 配信 JSON 実構造（抜粋）
```json
{
  "updatedAt": "2026-11-27T08:38:01.287Z",
  "isSample": false,
  "articles": [
    {
      "url": "https://www.channelnewsasia.com/business/china-stocks-rally-beijing-stronger-market-support-6586971",
      "region": "sea",
      "source": "CNA",
      "publishedAt": "2026-11-27T08:31:00.000Z",
      "originalTitle": "China stocks surge most in two years as Beijing vows stronger market support",
      "title": "中国政府が市場支援の強化を誓約する中、中国株はここ2年で最も大幅に上昇",
      "summary": "中国政府が市場への支援強化を示唆したことを受けて、中国の基準株価指数は約４％上昇し、２年以上ぶりの１日当たりの上昇幅を記録した。",
      "translationStatus": "translated"
    }
  ]
}
```

### 3.2 JSON スキーマ ↔ Room Entity マッピング定義

ローカルデータベース名: `world_news_portal.db`（`AppDatabase`, `version = 1`, `exportSchema = false`）。
テーブルは **記事本体（`articles`）**、**ブックマーク（`bookmarks`）**、**配信メタデータ（`feed_metadata`）** の3テーブルに分離設計しています。

#### テーブル1: `articles`（`ArticleEntity`）

| JSON キー（`NewsArticle`） | Room カラム名 | Kotlin 型 | 制約 / インデックス | デフォルト / 備考 |
|---|---|---|---|---|
| `url` | `url` | `String` | **`@PrimaryKey`** | 記事の一意識別子（正規URL） |
| `region` | `region` | `String` | NOT NULL | `us`, `eu`, `china`, `sea`, `india`, `mideast`, `latam` |
| `source` | `source` | `String` | NOT NULL | 配信メディア名（例: `CNA`, `Euronews`） |
| `publishedAt` | `publishedAt` | `String` | NOT NULL | ISO-8601 UTC 文字列 |
| `originalTitle` | `originalTitle` | `String` | NOT NULL | 原文タイトル |
| `title` | `title` | `String` | NOT NULL | 日本語翻訳タイトル |
| `summary` | `summary` | `String` | NOT NULL | 日本語要約文 |
| `translationStatus` | `translationStatus` | `String` | NOT NULL | 現行JSONでは `"translated"` |
| `imageUrl` *(任意・将来拡張用)* | `imageUrl` | `String?` | NULL 可 | DTO デフォルト `null`（現行JSONには未含有のため `null` として保存） |
| *(ローカル管理)* | `isInLatestFeed` | `Boolean` | NOT NULL | 最新同期の `news.json` に含まれる場合 `true`、配信落ちしたブックマーク残存記事は `false` |
| *(ローカル管理)* | `feedOrder` | `Int` | NOT NULL | `news.json` 配列内の並び順インデックス |

> **インデックス注記:** 現行スキーマは各テーブルの `@PrimaryKey` のみ定義しており、セカンダリ `@Index` は未設定です（最大数百件規模のためフルスキャン負荷は極小）。大規模キャッシュ拡張時は `articles(isInLatestFeed, feedOrder)` 等への追加を検討します `[未実装・予定]`。

#### テーブル2: `bookmarks`（`BookmarkEntity`）

| Room カラム名 | Kotlin 型 | 制約 | 備考 |
|---|---|---|---|
| `articleUrl` | `String` | **`@PrimaryKey`** | `articles.url` と結合する外部参照キー（`CASCADE` 削除は敢えて設定しない） |
| `bookmarkedAt` | `Long` | NOT NULL | 保存時刻（Epoch ミリ秒）。ブックマーク一覧の降順ソートに使用 |

#### テーブル3: `feed_metadata`（`FeedMetadataEntity`）

| JSON キー（`NewsResponse`） | Room カラム名 | Kotlin 型 | 制約 | デフォルト / 備考 |
|---|---|---|---|---|
| *(固定)* | `id` | `Int` | **`@PrimaryKey`** | `SINGLETON_ID = 0`（1行のみ保持） |
| `updatedAt` | `updatedAt` | `String` | NOT NULL | 配信元最終更新日時（オフライン時も画面ヘッダーに表示） |
| `isSample` | `isSample` | `Boolean` | NOT NULL | サンプルデータ判定フラグ（DTO デフォルト `false`） |
| *(ローカル管理)* | `lastSyncedAtEpochMillis` | `Long` | NOT NULL | ローカルDB同期完了時刻（Epoch ミリ秒） |

#### 結合クエリ（`ArticleWithBookmark`）
- **最新フィード購読 (`NewsDao.observeFeedArticles()`):** `articles LEFT JOIN bookmarks ON articles.url = bookmarks.articleUrl WHERE articles.isInLatestFeed = 1 ORDER BY articles.feedOrder ASC, articles.publishedAt DESC`
- **ブックマーク一覧購読 (`NewsDao.observeBookmarkedArticles()`):** `articles INNER JOIN bookmarks ON articles.url = bookmarks.articleUrl ORDER BY bookmarks.bookmarkedAt DESC`（`isInLatestFeed` 条件を外すことで配信終了後の記事も永続閲覧可能）

### 3.3 オフライン同期・ブックマーク保護ルール

#### 1. 再フェッチ時のアトミック同期（`NewsDao.syncFeed` `@Transaction`）
1. 既存の全記事に対して `UPDATE articles SET isInLatestFeed = 0` を実行。
2. 新規取得した `articles` を `isInLatestFeed = 1`・`feedOrder = index` で `@Upsert`（記事本文・タイトルを更新）。
3. **未ブックマークかつ最新配信外の古い記事のみ削除:**
   ```sql
   DELETE FROM articles
   WHERE isInLatestFeed = 0
     AND url NOT IN (SELECT articleUrl FROM bookmarks)
   ```
4. `feed_metadata` を `@Upsert` して最終更新日時を保存。

> **保護保証の根拠:** ブックマーク状態は独立した `bookmarks` テーブルに分離されているため、`articles` の再同期・`@Upsert` によって `isBookmarked` がリセットされることは構造的に発生しません。また、`bookmarks.articleUrl` は非NULLの主キーであるため、SQL の `NOT IN` サブクエリに `NULL` が混入する罠も回避されています。

#### 2. ブックマークトグルと孤立記事クリーンアップ（`NewsDao.toggleBookmark` `@Transaction`）
- 未登録時: `bookmarks` に `@Upsert` し `true` を返却。
- 登録済み時: `bookmarks` から削除し、当該記事が最新配信外（`isInLatestFeed = 0`）であれば `articles` の孤立レコードも削除して `false` を返却。

#### 3. 未ブックマーク記事の一括削除（`NewsDao.deleteUnbookmarkedArticles`）
```sql
DELETE FROM articles
WHERE url NOT IN (SELECT articleUrl FROM bookmarks)
```
削除行数（`Int`）を返却し、Room のテーブル変更監視により `observeTotalArticleCount()` と `observeBookmarkedArticleCount()` が自動的に最新件数を再送出します。

#### 4. オフライン・通信失敗時のフォールバック挙動（`NewsFeedViewModel.computeUiState`）

| ローカルキャッシュ状態 | 同期状態 | 表示 UI (`NewsUiState`) | ユーザー通知 |
|---|---|---|---|
| 未読込（`localSnapshot.isLoaded == false`） | 任意 | `Loading`（スケルトン） | なし（初期数msは SplashScreen が保持） |
| 0件（ニュース・ブックマーク共に空） | 同期中 | `Loading`（スケルトン） | なし |
| 0件（ニュース・ブックマーク共に空） | 同期失敗 | `Error`（全画面＋「もう一度読み込む」ボタン） | エラーメッセージ表示 |
| **1件以上あり** | 同期中 / 成功 | `Success`（キャッシュ即表示→最新へ自動更新） | なし |
| **1件以上あり** | **同期失敗（オフライン等）** | **`Success` 維持（エラー画面で潰さない）** | `SnackbarHost` に「オフラインのためキャッシュを表示しています」を表示 |

---

## 第4章：画面遷移・UI/UX仕様

### 4.1 画面遷移図とナビゲーション設計

`MainActivity.kt` の `NavHost`（Type-Safe Navigation Compose）と、全画面共通の3タブ `PopcornBottomBar`（`ui/theme/PopcornNavigationBar.kt`）により、親指ひとつで主要3画面を状態保持（`saveState = true`, `restoreState = true`, `launchSingleTop = true`）しつつ切り替えます。

```mermaid
flowchart LR
    SPLASH["SplashScreen API (Theme.WorldNewsPortal.Starting)"]
    NEWS["NewsFeedDestination (ニュース一覧 / NewsFeedRoute)"]
    BM["BookmarksDestination (ブックマーク / NewsFeedRoute)"]
    SET["SettingsDestination (設定 / SettingsRoute)"]
    SHEET["ArticleDetailSheet (ModalBottomSheet)"]
    CT["Chrome Custom Tabs (フォールバック: 標準ブラウザ)"]
    SHARE["OS 共有シート (Intent.ACTION_SEND)"]
    DLG_IMG["画像キャッシュ削除 確認AlertDialog"]
    DLG_ART["未ブックマーク記事削除 確認AlertDialog"]

    SPLASH -- "Room初回確認完了 (最大1000ms)" --> NEWS
    NEWS <--> BM
    NEWS <--> SET
    BM <--> SET
    NEWS -- "記事カードタップ" --> SHEET
    BM -- "記事カードタップ" --> SHEET
    SHEET -- "元記事を開く" --> CT
    SHEET -- "共有アイコン" --> SHARE
    SET -- "画像キャッシュを削除" --> DLG_IMG
    SET -- "未ブックマーク記事を削除" --> DLG_ART
```

> **ViewModel スコープ:** `NewsFeedViewModel` は `MainActivity` スコープ（`by viewModel()`）で生成し、`NewsFeedDestination` と `BookmarksDestination` で共有しています。これにより、タブ切替時の不要な再同期を防ぎ、スプラッシュ解除条件とも単一インスタンスで連携します。

### 4.2 デザインシステム（Web版踏襲テーマ）

`worldnewsportal.aipopcorn.jp/css/style.css` から抽出したカラーパレットをベースに、`ui/theme/Color.kt`・`Theme.kt`・`Type.kt` を定義しています。**Dynamic Color（壁紙連動色）は意図的に無効化**し、ポータル独自のブランド世界観を一貫して維持します。

#### コアカラーパレット（Light / Dark）

| Material 3 ロール | Light HEX | Dark HEX | Web版由来・用途 |
|---|---|---|---|
| `primary` | `#142D3A` | `#9AC9DC` | Web `--ink`（ディープティールスレート）。見出し・強調ボタン・セクション下線 |
| `secondary` | `#D55F26` *(元色 `#E77339`)* | `#F39564` | Web `--orange`（ポップコーンオレンジ）。ロゴドット・選択タブ・ライブドット・ブックマーク保存色 |
| `secondaryContainer` | `#FFF3DE` | `#4D2814` | Web `--cream`。ボトムナビ選択ピル・ブックマーク保護バッジ・ポップコーンロゴ背景 |
| `tertiary` | `#428776` | `#7FD0BC` | Web 南米アクセント由来ティールグリーン |
| `background` / `surface` | `#F8F8F4` | `#0E171C` | Web `--paper`（温かみのある紙面背景） / 深海スレート背景 |
| `surfaceContainerLowest` | `#FFFFFF` | `#132028` | 記事カード・トップバー・ボトムナビ・ボトムシート本体 |
| `onSurface` | `#142D3A` | `#EBF1F3` | 本文・記事見出し |
| `onSurfaceVariant` | `#607079` | `#A2B3BC` | Web `--muted` 調整（WCAG AA 確保）。要約文・ソース名・相対時間 |
| `outlineVariant` | `#E3E7E5` | `#283B46` | Web `--line`。カード外枠・区切り線 |

#### 7地域カラーバッジ（`regionBadgePaletteFor` / Web `config.js` 準拠）

| `region` コード | アイコン・日本語ラベル | 英字アイブロウ | Light（背景 / 文字） | Dark（背景 / 文字） |
|---|---|---|---|---|
| `null` *(すべて)* | 🌐 すべて | `THE LATEST` / `WORLD` | — | — |
| `us` | 🇺🇸 アメリカ | `AMERICA` | `#ECF0F4` / `#4F6580` | `#223344` / `#AAC4E0` |
| `eu` | 🇪🇺 EU | `EUROPE` | `#EAF0FB` / `#4B68A5` | `#21314F` / `#A8C2F5` |
| `china` | 🇨🇳 中国 | `CHINA` | `#FBEEE9` / `#A3604C` | `#462820` / `#F2B19E` |
| `sea` | 🌏 東南アジア | `SOUTHEAST ASIA` | `#EAF4EE` / `#538166` | `#1E3A2A` / `#9FD6B4` |
| `india` | 🇮🇳 インド | `INDIA` | `#FFF1DF` / `#A57935` | `#45341A` / `#F2CA88` |
| `mideast` | 🕌 中東 | `MIDDLE EAST` | `#F0EBF7` / `#826299` | `#352647` / `#D2B5EB` |
| `latam` | 🌎 南米 | `SOUTH AMERICA` | `#EAF4F2` / `#428776` | `#193C36` / `#93D9C8` |

#### タイポグラフィ & Edge-to-Edge
- **タイポグラフィ (`ui/theme/Type.kt`):** `headlineSmall`（22sp ExtraBold）・`titleLarge`（20sp ExtraBold）・`titleMedium`（16sp Bold）・`bodyLarge`（15.5sp / 行高 28sp、リーダー要約全文向け）・`bodyMedium`（13.5sp / 行高 22sp）・`labelSmall`（10sp Bold / 字間 1.1sp、英字アイブロウ向け）。
- **Edge-to-Edge:** `MainActivity.onCreate()` で `enableEdgeToEdge()` を実行。各画面は単一の Material 3 `Scaffold` を使用し、`TopAppBar`・`NavigationBar`・`innerPadding` およびボトムシートの `navigationBarsPadding()` でシステムバー被りを防止しています。

### 4.3 各画面の機能・コンポーネント仕様

#### 1. ニュース一覧画面（`NewsFeedRoute` / `NewsFeedScreen`）
- **トップバー:** `TopAppBarDefaults.enterAlwaysScrollBehavior()` を `Scaffold` の `nestedScroll` に接続。`🍿 海外ニュースポータル / ポップコーン.` ブランドロゴと、インライン検索バーへ切り替わる検索ボタンを配置。
- **地域タブ:** `PrimaryScrollableTabRow`（ポップコーンオレンジのインジケーター付き）で7地域＋「すべて」を切り替え。タブ切替時に `listState.animateScrollToItem(0)` でリスト先頭へスムーズスクロール。
- **検索・更新:** トップバーのキーワード検索はタイトル・原文タイトル・要約・メディア名・地域名に部分一致（大文字小文字無視）。`PullToRefreshBox` でプルリフレッシュを実行。
- **記事カード (`NewsArticleCard`):** 角丸 `16.dp`・1dp 枠線の `OutlinedCard`。上部に地域カラーピルバッジ＋メディア名＋相対時間（`たった今` / `15分前` / `2時間前` / `昨日` / `3日前` / `M/d`）。中央に最大3行見出し（`Ellipsis`）＋最大2行要約文と右側 `72.dp` 角丸 `12.dp` サムネイル（`heroImageUrl` 存在時は上部 `16:9` ヒーロー画像）。下部に原文タイトルと `animateColorAsState`＋スプリング `scale` バウンス付きブックマークボタンを配置。
- **3状態 (`sealed interface NewsUiState`):**
  - `Loading`: パルスアニメーション付きスケルトンカード4枚
  - `Success`: 記事一覧（検索・フィルタ0件時は「すべてのニュースを見る」リセットボタン付き空状態）
  - `Error`: 警告アイコン・エラーメッセージ・「もう一度読み込む」ボタン

#### 2. ブックマーク画面（`BookmarksDestination` → `NewsFeedRoute(displayMode = BOOKMARKS)`）
- Room の `observeBookmarkedArticles()` を監視し、保存日時の新しい順に一覧表示（配信終了後の記事も閲覧可能）。
- ニュース一覧と共通の地域タブ・キーワード検索・記事詳細リーダー・ブックマーク解除がそのまま機能。
- 保存済み記事が0件の場合は専用の空状態（ブックマークアイコン＋保存手順ガイド）を表示。
- ボトムナビゲーションの「ブックマーク」タブには現在の保存件数バッジをリアルタイム表示。

#### 3. 記事詳細リーダー（`ArticleDetailSheet` — `ui/feed/ArticleDetailSheet.kt`）
- **シート設定:** Material 3 `ModalBottomSheet`（`rememberModalBottomSheetState(skipPartiallyExpanded = true)`・上部角丸 `24.dp`・`BottomSheetDefaults.DragHandle()`）。下スワイプ／背景タップで閉じる。
- **2段構成レイアウト:**
  - **上部スクロール領域 (`Modifier.weight(1f, fill = false).verticalScroll(...)`):**
    1. サムネイル画像（`heroImageUrl != null` 時のみ幅いっぱい・`16:9`・角丸 `16.dp`・一覧と同一キャッシュキーで即描画。`null` 時は非表示）
    2. メタ情報行（地域カラーピルバッジ＋ファビコン・ソース名＋相対時間）
    3. 日本語タイトル全文（`titleLarge`・太字・`lineHeight = 30.sp`・省略なし）＋原文タイトル＋公開日時（`MM/dd HH:mm`）
    4. `HorizontalDivider`＋`SUMMARY / 要約` ラベル＋要約全文（`bodyLarge`・`lineHeight = 28.sp`・省略なし。空時は「要約テキストはありません。元記事から詳細をご確認ください。」）＋自動翻訳注記
  - **下部固定アクションバー (`Surface` + `navigationBarsPadding()`):**
    - ブックマークボタン（`OutlinedButton`: 保存済み「保存済み」塗りつぶし／未保存「あとで読む」枠線、タップで即座に Room 更新）
    - 共有ボタン（`FilledTonalIconButton`: `Intent.ACTION_SEND` でタイトル＋URL を共有）
    - 元記事を開くボタン（`Button` / `Modifier.weight(1f)`・プライマリ強調: `CustomTabsIntent` 起動＋`Intent.ACTION_VIEW` フォールバック）
- **リアルタイム同期:** `NewsFeedViewModel` は選択記事のURL（`selectedArticleId: String?`）のみを保持し、最新の Room `Flow` スナップショットから `selectedArticle` を導出するため、シート内のブックマーク操作がシート表示と背後カードへ遅延なく同時反映されます。

#### 4. 設定・メンテナンス画面（`SettingsRoute` / `SettingsScreen` / `SettingsViewModel`）
- **ヘッダー & 共通ボトムバー:** `TopAppBarDefaults.pinnedScrollBehavior()`（アイブロウ `STORAGE & DATA` / タイトル「設定」）と3タブ `PopcornBottomBar`（Room 連動ブックマーク件数バッジ付き）を配置。
- **ストレージ・キャッシュセクション（Coil 3）:**
  - `LifecycleEventEffect(Lifecycle.Event.ON_RESUME)` および初期化時に `Dispatchers.IO` 上で `SingletonImageLoader.get(context).diskCache` の `size`・`maxSize` を計測し、`"24.5 MB / 150.0 MB"` 形式と `LinearProgressIndicator` で表示。
  - 「画像キャッシュを削除」ボタン（`usedBytes == 0L` 時は `enabled = false`）。確認 `AlertDialog` 後に `diskCache?.clear()` と `memoryCache?.clear()` を `Dispatchers.IO` で実行し、再計測結果（`0.0 MB / 150.0 MB`）と Snackbar（「画像キャッシュを削除しました」）を表示。
- **記事データ管理セクション（Room DB）:**
  - `observeTotalArticleCount()` と `observeBookmarkedArticleCount()` を `SettingsViewModel` で `combine` し、「キャッシュ記事数: 全 ○ 件（うち未ブックマーク ○ 件）」「ブックマーク記事数: ○ 件（保護対象）」をリアルタイム表示。
  - 「未ブックマークの記事キャッシュを削除」ボタン（未ブックマークが0件時は `enabled = false`）。確認 `AlertDialog` 後に `clearUnbookmarkedArticles()` を実行し、Snackbar（「○件のキャッシュ記事を削除しました」）を通知。件数表示は Room の `Flow` により自動更新。
- **ポータル案内カード (`PortalAboutCard`):** 画面下部に「ABOUT POPCORN / 海外ニュースポータル ポップコーン」概要カードを配置。

### 4.4 アプリアイコン・起動画面仕様

- **Adaptive Icon（ベクターXML構成）:**
  - 背景 (`ic_launcher_background.xml`): `#1E4355 → #142D3A → #0B1C25` グラデーション＋微細軌道リング
  - 前景 (`ic_launcher_foreground.xml`): 地球儀グリッド（`#F8F8F4`）＋ポップコーンオレンジビーコン（`#E77339` / `#FFF3DE`）。全モチーフを中央 `66dp` セーフゾーン（半径 `33dp` に対し最大中心距離 `28.0dp`、四辺余白 `24dp` 以上）内に配置
  - モノクロ (`ic_launcher_monochrome.xml`): Android 13+ テーマアイコン対応の単色ベクター
  - マスク検証: `LauncherIconPreview.kt` にて円形・角丸四角形・ティアドロップ型・`66dp` セーフゾーンガイド・モノクロのプレビューを整備
  - リソース配置: `minSdk = 26` のため `res/mipmap-anydpi/ic_launcher.xml`・`ic_launcher_round.xml` に統合（Lint `ObsoleteSdkInt` 警告ゼロ）
- **Android 12+ SplashScreen API:**
  - テーマ: `res/values/themes.xml`（背景 `#F8F8F4`）および `res/values-night/themes.xml`（背景 `#0E171C`）に `Theme.WorldNewsPortal.Starting` を定義し、`ic_splash_icon.xml`（`192dp` / `viewport 288×288`、中央メダリオン径 `128/288`）を指定。`postSplashScreenTheme` に `Theme.WorldNewsPortal` を設定。
  - 起動制御 (`MainActivity.onCreate()`): `super.onCreate(savedInstanceState)` の直前に `installSplashScreen()` を呼び出し、`NewsFeedViewModel.isInitialLocalCheckComplete`（Room 初回確認完了または最大 `1000ms` タイムアウト）まで `setKeepOnScreenCondition` で保持。終了時は `260ms` のフェードアウト＋微拡大アニメーション（`setOnExitAnimationListener`）で遷移。

---

## 第5章：キャッシュ・パフォーマンス・非機能要件

### 5.1 画像キャッシュ戦略（Coil 3）

`WorldNewsApplication` に `SingletonImageLoader.Factory` を実装し、アプリ全体で最適化された単一の `ImageLoader` を共有しています。

| 設定項目 | 設定値・仕様 | 意図・効果 |
|---|---|---|
| ネットワーク基盤 | `KtorNetworkFetcherFactory`（Koin 管理の画像専用 `HttpClient(OkHttp)`, `expectSuccess = false`, `followRedirects = true`, 15秒タイムアウト） | アプリ全体の HTTP 通信を Ktor Client (OkHttp) に統一しつつ、Coil が HTTP ステータスを直接ハンドリング可能にする。 |
| メモリキャッシュ | `MemoryCache.Builder().maxSizePercent(context, 0.25)` | 利用可能メモリの 25% を上限とし、スクロール時の即時再描画を実現。 |
| ディスクキャッシュ | `context.cacheDir.resolve("image_cache")` / 上限 `150 MB`（`150L * 1024L * 1024L`） | ニュースサムネイル・ファビコンを大量にオフライン保持。 |
| HTTPキャッシュヘッダー対策 | **`CacheControlCacheStrategy` を意図的に未適用**（デフォルトのディスクキャッシュ優先を維持） | 外部ニュースサイトが返す `Cache-Control: no-cache` や短い `max-age` によるキャッシュ破棄を防止し、オフライン表示を維持。 |
| `ImageRequest` 最適化 | `memoryCacheKey(url)`・`diskCacheKey(url)`・`CachePolicy.ENABLED`・`crossfade(true)`（`rememberCachedImageRequest` で一覧とリーダーシート間で共有） | リダイレクトやクエリ揺れによるキャッシュミスを防止し、一覧→詳細シート遷移時の即時描画とちらつき抑制を実現。 |
| ダウンサンプリング & フォールバック | 固定サイズ（ヒーロー `16:9` / カードサムネイル枠 `72.dp`・画像 `40.dp` / メタデータ内ファビコン `16.dp`・リーダー内 `18.dp`）指定＋グラデーション `Painter`・ベクターアイコン・メディア頭文字フォールバック | メモリ消費削減と、オフライン／画像エラー時のレイアウト崩れ防止。 |

### 5.2 セキュリティ・プライバシー

| 項目 | 現行仕様・ステータス |
|---|---|
| 個人情報の取り扱い | ユーザーアカウント・位置情報・広告ID・トラッキング情報は一切収集・送信しない。ブックマーク・キャッシュはすべて端末ローカル（Room / `cacheDir`）にのみ保存。 |
| 通信プロトコル（HTTPS） | API エンドポイント（`https://worldnewsportal.aipopcorn.jp/data/news.json`）およびファビコン取得URLはすべて `https://` 固定。Android 9 (API 28)+ では OS デフォルトで Cleartext 通信無効。 |
| Cleartext 明示無効化（API 26–27 向け） | `AndroidManifest.xml` の `android:usesCleartextTraffic="false"` 明示および `network_security_config.xml` の追加は `[未実装・予定]`。 |
| 外部 URL 起動の安全性 | `NewsFeedRoute.openArticleInCustomTabs()` で `url.toUri()` を検証し、`http` / `https` スキーム以外（`javascript:`, `file:`, `intent:` 等）を拒否。`CustomTabsIntent` 失敗時は `Intent.ACTION_VIEW` へ安全にフォールバックし、例外を捕捉する。 |
| OS 共有 Intent | `Intent.ACTION_SEND`（`text/plain`）を `Intent.createChooser` 経由かつ `runCatching` で安全に起動。 |
| リリース難読化・ログ削除（R8 / ProGuard） | `buildTypes.release` で `isMinifyEnabled = true`・`isShrinkResources = true` を有効化済み（`proguard-android-optimize.txt` + `app/proguard-rules.pro`）。本番ビルドでは `android.util.Log` の `v`/`d`/`i` を `-assumenosideeffects` で自動削除。 |

---

## 第6章：品質保証・テスト・CI/CD仕様

### 6.1 単体テスト仕様

ローカル JVM 単体テスト（`app/src/test/`）は `./gradlew testDebugUnitTest` でエミュレータ不要・高速に実行できます。

| テストクラス（ファイルパス） | テスト基盤 | 検証内容（テストケース数） | ステータス |
|---|---|---|---|
| `NewsDaoDeletionTest` (`data/local/NewsDaoDeletionTest.kt`) | Robolectric `4.16.1` + Room インメモリDB + `runTest` | 未ブックマーク3件削除＋ブックマーク2件保護、全件ブックマーク時0件削除、空DB時の境界値（0返却・例外なし）、削除前後の件数 `Flow` 自動更新（計4件） | 実装済み |
| `DefaultNewsRepositoryTest` (`data/repository/DefaultNewsRepositoryTest.kt`) | インメモリ Fake `NewsDao` + Fake `NewsApiService` | 再同期時のブックマーク保護＆配信落ちブックマーク保持・解除時クリーンアップ、更新記事のブックマーク維持、オフライン失敗時のキャッシュ保持、未ブックマーク一括削除と件数 `Flow` 更新（計4件） | 実装済み |
| `NewsFeedMapperTest` (`ui/feed/NewsFeedMapperTest.kt`) | JUnit 4 | 日時変換、日本語相対時間（`たった今`〜`M/d`）、Web7地域ラベル、ファビコンURL・頭文字抽出、カテゴリ集計、オフラインキャッシュ維持＋Snackbar、キャッシュ0件エラー、ブックマーク内フィルタ、`selectedArticleId` からのリアルタイムブックマーク同期（計10件） | 実装済み |
| `ImageCacheSizeFormatterTest` (`data/repository/ImageCacheSizeFormatterTest.kt`) | JUnit 4 | MB表記（`0.0 MB`, `24.5 MB / 150.0 MB`）、`SettingsViewModel.buildUiState` による使用率・0バイト/未ブックマーク0件時のボタン非活性検証（計3件） | 実装済み |
| `NewsModelsTest` (`data/model/NewsModelsTest.kt`) | JUnit 4 | 実 `news.json` スキーマのデシリアライズおよび未知フィールド無視（`ignoreUnknownKeys = true`）（計1件） | 実装済み |
| `NewsFeedViewModelTest` / `SettingsViewModelTest`（Turbine 結合テスト） | `app.cash.turbine:turbine` + `Dispatchers.setMain` + Fake Repository | ViewModel インスタンス自身の `StateFlow` 時系列排出（初期化→同期→オフライン通知→ブックマークトグル→設定削除）の直接検証 | `[未実装・予定]` |

### 6.2 CI/CD パイプライン（GitHub Actions）

定義ファイル: `.github/workflows/android-ci.yml`

| 項目 | 設定内容 |
|---|---|
| トリガー (`on`) | `main` ブランチへの `push` / `pull_request`、および手動実行（`workflow_dispatch`） |
| 権限 (`permissions`) | `contents: read`（最小権限） |
| 同時実行制御 (`concurrency`) | `group: ${{ github.workflow }}-${{ github.ref }}` / `cancel-in-progress: true`（連続プッシュ時の古い実行を自動キャンセル） |
| ランナー & セットアップ | `ubuntu-latest` / `actions/checkout@v4` / `actions/setup-java@v4`（`temurin`, Java `21`）/ `gradle/actions/setup-gradle@v4`（Gradle 依存関係＆ビルドキャッシュ自動有効化）/ `chmod +x gradlew` |
| 実行ジョブ順序 | **1. `test-and-build`:**<br>① `./gradlew testDebugUnitTest --stacktrace`（全単体テスト）<br>② `./gradlew assembleDebug --stacktrace`（KSP生成・Debug APKビルド）<br>**2. `doc-sync-check`（`pull_request` 時のみ、並列実行）:**<br>`app/src/main/` 配下の `.kt` または `libs.versions.toml` に変更があり `docs/SPECIFICATION.md` が差分に含まれない場合、`::warning::` アノテーションと `$GITHUB_STEP_SUMMARY` で更新確認を通知（警告のみ・ビルドは落とさない） |
| アーティファクト保存 (`actions/upload-artifact@v4`) | - `unit-test-report`（`if: always()`, `app/build/reports/tests/testDebugUnitTest/`）<br>- `app-debug-apk`（`app/build/outputs/apk/debug/*.apk`, `if-no-files-found: error`） |
| 静的解析（Android Lint）の CI 組み込み | ローカルでは `./gradlew lintDebug` でコード・リソース警告 0件を確認済み。CI ステップへの追加は `[未実装・予定]`。 |

#### リリース自動ビルドワークフロー（`.github/workflows/release-aab.yml`）

| 項目 | 設定内容 |
|---|---|
| トリガー (`on`) | `v*.*.*` 形式のタグ `push`（例: `v1.0.0`）および手動実行（`workflow_dispatch`） |
| 権限 (`permissions`) | `contents: write`（GitHub Releases の自動作成およびアセット添付用） |
| ランナー & セットアップ | `ubuntu-latest` / `actions/checkout@v4` / `actions/setup-java@v4`（`temurin`, Java `21`）/ `gradle/actions/setup-gradle@v4` / `chmod +x gradlew` |
| 品質ゲート & ビルド | 1. `./gradlew testDebugUnitTest --stacktrace`（全単体テスト通過を必須条件とする）<br>2. GitHub Secrets（`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`）から一時 `release-keystore.jks` と `keystore.properties` を復元（`chmod 600`）<br>3. `./gradlew bundleRelease --stacktrace`（R8・リソース圧縮・署名済み AAB 生成） |
| 成果物保存 & Release | - **Artifacts (`actions/upload-artifact@v4`):** `release-aab-${{ github.ref_name }}` として `app-release.aab` と `mapping.txt` を保存（ログイン済みの管理者・コラボレーターのみ取得可能）<br>- **GitHub Releases (`softprops/action-gh-release@v2`):** タグプッシュ時（`startsWith(github.ref, 'refs/tags/')`）に `tag_name: ${{ github.ref_name }}`・`draft: true`（下書き保存）・`generate_release_notes: true` で Draft Release を自動作成・更新し、`world-news-portal-<tag>.aab` と `mapping-<tag>.txt` を添付。Public リポジトリでも一般ユーザーへ即座に公開されず、管理者のみダウンロード可能（公開は手動で「Publish release」を実行） |
| セキュリティクリーンアップ | 成否にかかわらず `if: always()` ステップで `rm -f release-keystore.jks keystore.properties` を実行し、ランナー上から秘密鍵と設定ファイルを確実に削除 |

> **詳細なリリース運用手順:** アップロード鍵（`release.jks`）生成、Base64 変換、GitHub Secrets 登録、タグプッシュ（`refs/tags/v*.*.*`）、および Google Play Console / `bundletool` による実機検証手順については [docs/RELEASE_GUIDE.md](./RELEASE_GUIDE.md) を参照してください。

### 6.3 ドキュメント同期ガード（Git `pre-commit` フック）

- **ファイル構成:**
  - フック本体: `scripts/hooks/pre-commit`（POSIX 互換シェルスクリプト `#!/bin/sh`）
  - セットアップスクリプト: `scripts/setup-hooks.sh`（`.git` 存在検証・既存フック差分時の自動バックアップ付きで `.git/hooks/pre-commit` へコピー＆実行権限付与）
- **チェック条件:** `git diff --cached --name-only --diff-filter=ACMR` に以下のいずれかが含まれ、かつ `docs/SPECIFICATION.md` がステージングに含まれていない場合に、検知ファイル一覧と赤字太字のエラーメッセージを標準エラー出力して `exit 1` でコミットをブロックする。
  - `app/src/main/` 配下のファイル（`.kt`, `.xml` 等）
  - `gradle/libs.versions.toml`
  - `app/build.gradle.kts` / ルート `build.gradle.kts`
- **対象外・例外対応:** 単体テスト（`app/src/test/`）のみの変更等はそのまま通過する。仕様変更を伴わない軽微な修正時は `git commit --no-verify` でスキップ可能。

### 6.4 リリースビルド・Google Play 公開仕様（R8 / AAB / 署名管理）

| 項目 | 設定・仕様 | 参照ファイル |
|---|---|---|
| コード縮小・難読化・リソース圧縮 | `isMinifyEnabled = true` / `isShrinkResources = true`（`proguard-android-optimize.txt` + `app/proguard-rules.pro`、R8 Full Mode 対応） | `app/build.gradle.kts`, `app/proguard-rules.pro` |
| ネイティブデバッグシンボル | `ndk { debugSymbolLevel = "FULL" }`（Google Play Console 向けクラッシュ解析シンボルを AAB へ自動同梱） | `app/build.gradle.kts` |
| AAB 出力・マッピング | `./gradlew bundleRelease` により `app/build/outputs/bundle/release/app-release.aab`（検証時約 4.6 MB）および `app/build/outputs/mapping/release/mapping.txt`（AAB 内にも自動同梱）を生成 | `app/build.gradle.kts` |
| 署名設定の外部化 (`signingConfigs.release`) | ルート `keystore.properties`（`storeFile`, `storePassword`, `keyAlias`, `keyPassword`）または環境変数（`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`）から安全に読み込み。未設定環境でも設定フェーズや Debug ビルドが失敗しないよう存在チェックで安全に分岐。 | `app/build.gradle.kts`, `keystore.properties.example` |
| 秘密鍵の保護 | `.gitignore` に `keystore.properties`・`*.jks`・`*.keystore` を明示登録し、リポジトリ混入を防止 | `.gitignore` |
| ProGuard ルール要点 | ① `kotlinx.serialization`（`data.model.**` および `@Serializable` 付与の Navigation ルート・`$$serializer`・`Companion`・`serializer()` 保持）<br>② Ktor (OkHttp) / Coroutines の不要警告抑制（`-dontwarn`）<br>③ Room `@Entity` / `@Dao` / `RoomDatabase` 実装コンストラクタ保持<br>④ Koin DI 対象（`ViewModel`・アプリ内公開コンストラクタ）保持＆Coil 3 `-dontwarn`<br>⑤ `android.util.Log`（`v`, `d`, `i`, `isLoggable`）の本番削除 | `app/proguard-rules.pro` |


