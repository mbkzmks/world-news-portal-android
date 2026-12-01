# リリース運用ガイド（Google Play 公開・署名・AAB 自動ビルド）

本書は、World News Portal Android（海外ニュース ポップコーン）のアップロード鍵生成から、GitHub Actions（`.github/workflows/release-aab.yml`）による署名済み AAB 自動ビルド、および実機検証・Google Play 公開までの運用手順をまとめた公式ガイドです。

---

## 1. アップロード鍵（`release.jks`）の作成とバックアップ

Google Play アプリ署名（Play App Signing）で使用する **アップロード鍵（`release.jks` / エイリアス `upload-key`）** を `keytool` で作成します。

> **重要（Git 管理禁止）:** 生成した `.jks` ファイルおよび `keystore.properties` は `.gitignore` で除外されています。**絶対にリポジトリへコミット・プッシュしないでください。**

### 1.1 `keytool` によるアップロード鍵生成コマンド

任意の安全なローカルディレクトリ（プロジェクト外、または `.gitignore` 対象のプロジェクトルート）で実行します。

```bash
keytool -genkeypair -v \
  -keystore release.jks \
  -storetype PKCS12 \
  -alias upload-key \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

プロンプトに従い、以下を入力します：
- キーストアパスワード（`ANDROID_KEYSTORE_PASSWORD` として使用）
- 鍵パスワード（`ANDROID_KEY_PASSWORD` として使用。PKCS12 形式ではキーストアパスワードと同一にするのが推奨されます）
- 氏名・組織名・国コード（例: `JP`）などの識別情報

> **macOS で `keytool` が見つからない場合:** Android Studio 同梱の JBR にある `keytool` を利用できます。
> ```bash
> "/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool" -genkeypair -v \
>   -keystore release.jks \
>   -storetype PKCS12 \
>   -alias upload-key \
>   -keyalg RSA \
>   -keysize 2048 \
>   -validity 10000
> ```

### 1.2 バックアップ注意事項（必須）

- **`release.jks` の原本** と **パスワード・エイリアス（`upload-key`）** は、パスワードマネージャー（1Password 等）およびオフライン暗号化ストレージの **2箇所以上** に必ずバックアップしてください。
- アップロード鍵を紛失した場合、そのままでは Google Play へのアップデート配信ができなくなり、Google Play Console 上でのアップロード鍵リセット申請（反映まで数日待機）が必要になります。
- ローカルで手動ビルド（`./gradlew bundleRelease`）を行う場合は、`keystore.properties.example` を `keystore.properties` にコピーして `storeFile`・`storePassword`・`keyAlias`・`keyPassword` を設定します。

---

## 2. `.jks` ファイルを改行なしの Base64 文字列へ変換する

GitHub Secrets へ登録するため、`release.jks` を **改行なしの1行 Base64 文字列** に変換します。

### macOS
```bash
# クリップボードへ直接コピー（推奨）
base64 -i release.jks | tr -d '\n' | pbcopy

# 標準出力へ表示して確認する場合
base64 -i release.jks | tr -d '\n'
```

### Linux
```bash
# 改行なしで標準出力
base64 -w 0 release.jks

# xclip を使ってクリップボードへコピーする場合
base64 -w 0 release.jks | xclip -selection clipboard
```

### Windows（PowerShell）
```powershell
# 改行なし Base64 をクリップボードへ直接コピー（推奨）
[Convert]::ToBase64String([IO.File]::ReadAllBytes(".\release.jks")) | Set-Clipboard

# 標準出力へ表示する場合
[Convert]::ToBase64String([IO.File]::ReadAllBytes(".\release.jks"))
```

> **補足:** `.github/workflows/release-aab.yml` 側でも復元時に `tr -d '\r\n '` で余分な改行・空白を除去してから `base64 --decode` する防御実装を行っていますが、登録時点でも改行なし1行で登録することを推奨します。

---

## 3. GitHub Secrets への登録手順

GitHub リポジトリ画面で以下の順に移動します：

1. リポジトリの **`Settings`** タブを開く
2. 左メニューの **`Secrets and variables` > `Actions`** を選択
3. **`Repository secrets`** セクションの **`New repository secret`** をクリックし、以下の **4つの Secret** を登録する

### 登録する 4 つの Secret 一覧（`.github/workflows/release-aab.yml` 準拠）

| Secret 名 | 登録する値 | 設定例 |
|---|---|---|
| `ANDROID_KEYSTORE_BASE64` | 手順2で変換した `release.jks` の改行なし Base64 文字列 | `MIIK...==` |
| `ANDROID_KEYSTORE_PASSWORD` | `release.jks` 作成時に設定したキーストアパスワード | `********` |
| `ANDROID_KEY_ALIAS` | `release.jks` 作成時に `-alias` で指定したエイリアス名 | `upload-key` |
| `ANDROID_KEY_PASSWORD` | 鍵パスワード（PKCS12 ではキーストアパスワードと同一） | `********` |

### セキュリティ補足（Public リポジトリでの扱い）
- **Public リポジトリであっても、GitHub Actions Secrets の値は外部ユーザーおよびリポジトリ閲覧者から一切閲覧できません。**
- 登録後はリポジトリ管理者であっても値を再表示することはできず（更新または削除のみ可能）、ワークフローログに誤って出力された場合も GitHub Actions が自動的に `***` でマスクします。
- さらに、`.github/workflows/release-aab.yml` ではジョブ終了時に `if: always()` で `rm -f release-keystore.jks keystore.properties` を実行し、ランナー上から復元ファイルを確実に削除します。
- フォークされたリポジトリからの Pull Request では Secrets は渡されません（本ワークフロー自体も `v*.*.*` タグプッシュまたは管理者による `workflow_dispatch` のみで動作します）。

---

## 4. リリースタグのプッシュと AAB 自動ビルド

`.github/workflows/release-aab.yml` は、**ブランチではなく `v*.*.*` 形式の Git タグ（`refs/tags/v*.*.*`）のプッシュ** をトリガーに実行されます。

### 4.1 リリース前チェック
1. `app/build.gradle.kts` の `versionCode`（Google Play アップロードごとに必ず前回より大きい整数へインクリメント）と `versionName`（タグと一致する例: `"1.0.0"`）を更新し、`main` ブランチへマージ・プッシュ済みであること。
2. `docs/SPECIFICATION.md` が最新コードと同期していること。

### 4.2 タグ作成とプッシュ手順（推奨コマンド）

ブランチ名との衝突を防ぐため、明示的に `refs/tags/` を付けてプッシュします。

```bash
# 最新の main を取得
git checkout main
git pull origin main

# リリースタグを作成（例: v1.0.0）
git tag v1.0.0

# タグのみを明示的にプッシュ（Release AAB ワークフローが自動起動）
git push origin refs/tags/v1.0.0
```

### 4.3 成果物の確認場所（自動出力される成果物）

全単体テスト（`./gradlew testDebugUnitTest`）が通過し、`./gradlew bundleRelease` が成功すると以下が自動生成されます：

- **GitHub Releases（`draft: true` による下書き保存 / リリースノート自動生成）:**
  - 出力アセット:
    - `world-news-portal-v1.0.0.aab`（署名済み・R8難読化・リソース圧縮・ネイティブデバッグシンボル同梱）
    - `mapping-v1.0.0.txt`（R8 難読化マッピングファイル）
  - **非公開ダウンロードと公開切替:** 作成されたリリースは **`Draft（下書き）`** 状態で保存されるため、**Public リポジトリであっても一般ユーザーには公開されず、リポジトリ管理者（自分）だけがリポジトリの `Releases` ページから `.aab` と `mapping.txt` をダウンロードできます。**
  - 同じタグ名の下書きリリースがすでに存在する場合でも、`draft: true` のままアセットが上書き更新・維持されます。
  - 外部へ正式に公開したい場合のみ、`Releases` ページの該当 Draft を開いて編集画面の **「Publish release」** ボタンから公開状態へ切り替えてください。
- **GitHub Actions Artifacts（ワークフロー実行画面からダウンロード可能）:**
  - アーティファクト名: `release-aab-v1.0.0`
  - 内容: `app-release.aab` および `mapping.txt`
  - ログイン済みのリポジトリ管理者・コラボレーターのみダウンロード可能です。

> **手動実行（`workflow_dispatch`）について:** GitHub Actions タブから **`Release AAB` > `Run workflow`** でタグを切らずに署名ビルドの疎通検証のみ行うこともできます（この場合は Artifacts のみ保存され、GitHub Release は作成されません）。

### 4.4 トラブルシューティング（誤って同名ブランチを作成した場合・タグ打ち直し）

#### 誤って `v1.0.0` という名前のブランチを作成・プッシュしてしまった場合
`git push origin v1.0.0` は同名のブランチとタグが存在すると曖昧になり失敗したり、意図せずブランチとしてプッシュされたりします。以下のコマンドでブランチを削除してください。

```bash
# ローカルの誤作成ブランチを削除
git branch -D v1.0.0

# リモートの誤作成ブランチを削除（refs/heads/ を明示）
git push origin :refs/heads/v1.0.0
```

#### タグを打ち直して再ビルドしたい場合
```bash
# 1. ローカルタグを削除
git tag -d v1.0.0

# 2. リモートタグを削除
git push origin :refs/tags/v1.0.0

# 3. 必要に応じて GitHub 上の古い Draft Release を削除

# 4. 修正コミット後に再度タグを打ってプッシュ
git tag v1.0.0
git push origin refs/tags/v1.0.0
```

---

## 5. 生成された `.aab` の実機検証手順

R8 によるコード縮小・難読化を有効化しているため、Google Play の製品版へ公開する前に **必ず実機で起動・主要導線（ニュース一覧、オフラインキャッシュ、ブックマーク、記事リーダー、Custom Tabs、設定画面）を検証** してください。

### 方法 A：Google Play Console 内部テスト（推奨）
1. GitHub Releases の Draft（または Actions Artifacts）から `world-news-portal-v1.0.0.aab` をダウンロードする。
2. Google Play Console を開き、**`テスト` > `内部テスト` > `新しいリリースを作成`** へ進む。
3. ダウンロードした `world-news-portal-v1.0.0.aab` をアップロードする（初回は Play App Signing が自動有効化され、アップロード鍵証明書が登録される）。
4. 必要に応じて `mapping-v1.0.0.txt` が自動同梱されていることを確認（AAB 内の `BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map` に自動格納済み）。
5. 内部テスター用のオプトイン URL から実機へインストールし、動作を確認する。

### 方法 B：`bundletool` を使ったローカル実機インストール検証
Google Play Console へアップロードする前に、手元の Android 実機（USB デバッグ有効）へ `.aab` から生成した端末最適化 APK を直接インストールして検証できます。

#### 1. `bundletool` の導入（macOS / Homebrew の例）
```bash
brew install bundletool
```
> Homebrew を使わない場合は [GitHub google/bundletool](https://github.com/google/bundletool/releases) から `bundletool-all-<version>.jar` をダウンロードし、`java -jar bundletool-all.jar ...` で実行してください。

#### 2. `.aab` から `.apks` を生成して接続実機へインストール
```bash
# 接続中の端末を確認
adb devices

# .aab から接続端末向けの署名済み .apks を生成
bundletool build-apks \
  --bundle=world-news-portal-v1.0.0.aab \
  --output=world-news-portal-v1.0.0.apks \
  --connected-device \
  --ks=release.jks \
  --ks-pass=pass:<KEYSTORE_PASSWORD> \
  --ks-key-alias=upload-key \
  --key-pass=pass:<KEY_PASSWORD>

# 実機へインストール
bundletool install-apks --apks=world-news-portal-v1.0.0.apks
```

> **検証時の確認チェックリスト:**
> - [ ] SplashScreen から白画面チラつきなくニュース一覧が表示されること
> - [ ] `news.json` の JSON デシリアライズ（`kotlinx.serialization`）が R8 難読化後も正常動作すること
> - [ ] Type-Safe Navigation（ニュース・ブックマーク・設定の3タブ遷移）でクラッシュしないこと
> - [ ] 記事タップで `ArticleDetailSheet` が開き、ブックマークトグル・OS共有・Chrome Custom Tabs が正常動作すること
> - [ ] 機内モード（オフライン）再起動時に Room キャッシュ記事・ブックマーク・Coil 3 画像が表示され、オフライン通知 Snackbar が出ること
> - [ ] 設定画面の画像キャッシュ使用量表示・削除および未ブックマーク記事削除（ブックマーク保護）が正常動作すること

検証完了後、一時生成した `world-news-portal-v1.0.0.apks` は削除してください。
