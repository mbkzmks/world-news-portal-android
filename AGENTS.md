# World News Portal Android App 開発指示書

あなたはシニアAndroidエンジニアです。以下の技術スタックと厳格な制約に従って実装してください。

## 1. 技術スタック（指定外ライブラリの勝手な追加は禁止）
- **言語:** Kotlin（100% Kotlin。Javaコードは一切書かない）
- **UI:** Jetpack Compose + Material 3（Single Activity構成）
- **画面遷移:** Type-Safe Navigation Compose（または Jetpack Navigation 3）
- **状態管理:** ViewModel + `StateFlow`（`collectAsStateWithLifecycle()` で購読）
- **DI:** Koin（軽量構成のためHilt/Daggerは使わない）
- **通信:** Ktor Client (OkHttpエンジン) + `kotlinx.serialization`
- **画像表示:** Coil 3 (`coil3.compose.AsyncImage`)
- **記事閲覧:** AndroidX Browser (`CustomTabsIntent` でアプリ内ブラウザ起動)
- **ビルド管理:** `build.gradle.kts` + `libs.versions.toml`（Version Catalog）

## 2. 禁止事項（レガシー実装の完全排除）
- XMLレイアウト（`res/layout/*.xml`）、`ViewBinding`、`DataBinding`
- `Fragment`、`LiveData`、`MutableLiveData`、`RxJava`、`kapt`、`Gson`、`Retrofit`
- 画面Composable内での直接的なAPI通信やビジネスロジック記述

## 3. アーキテクチャと設計ルール
- **パッケージ構成:** `data/`（API・モデル・Repository）、`ui/feed/`（ニュース一覧画面）、`ui/theme/`、のシンプルな階層構造にする。
- **UDF（単方向データフロー）:** 画面状態は `sealed interface NewsUiState`（`Loading` / `Success` / `Error`）で表現する。
- **ステートレスUI:** `NewsFeedRoute`（ViewModel接続）と `NewsFeedScreen`（純粋なUIと `@Preview`）を分離する。
- **キャッシュ・エラー耐性:** JSONの未知のフィールドは無視する設定（`ignoreUnknownKeys = true`）を必ず有効にする。