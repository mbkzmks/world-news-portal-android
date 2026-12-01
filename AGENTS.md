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

## 4. 仕様書（`docs/SPECIFICATION.md`）の自動同期ルール（完了定義）
- **必須同期:** 機能追加・UI/UX変更・DBスキーマ変更・API通信仕様変更・ライブラリ追加/更新・ビルド/CI設定変更など、仕様に影響するコード修正を行った場合は、タスクを完了とする前に必ず `docs/SPECIFICATION.md` の該当箇所を最新コードと一致するように更新すること。
- **更新除外:** 仕様に影響しないタイポ修正、コメント修正、挙動を変えない内部リファクタリングのみの場合は更新不要とする。
- **完了報告の義務:** すべての作業完了時の報告メッセージに、必ず以下のいずれかを1行明記すること。
  - `docs/SPECIFICATION.md 更新: [更新した章・項目名]`
  - `docs/SPECIFICATION.md 更新: なし（仕様変更を伴わない修正のため）`
