# GitHub Repository සහ Actions Secrets සැකසුම් මාර්ගෝපදේශය (GITHUB_SETUP_GUIDE_SI.md)

## 1. Repository තොරතුරු
- **GitHub Owner:** `skmindada-saku`
- **Repository Name:** `kegalle-officers-contact`
- **URL:** `https://github.com/skmindada-saku/kegalle-officers-contact`
- **Visibility:** **Public** (App එක තුළ ඇති GitHub Live Update පරීක්ෂාව Authentication token නොමැතිව ක්‍රියාත්මක වීමට Public Release අවශ්‍ය වේ).

## 2. GitHub Repository Settings -> Secrets and variables -> Actions

### Secrets (රහස්‍ය අගයන් — කිසිවෙකුට නොපෙනේ)
| Secret Name | අගය (Value) |
|---|---|
| `FIREBASE_API_KEY` | Firebase Android API Key |
| `FIREBASE_APP_ID` | `1:357052533342:android:1ed4f83ed83ca4422582cf` |
| `FIREBASE_PROJECT_ID` | `kegalle-police-contacts` |
| `SIGNING_KEY_BASE64` | Base64-encoded Release Keystore (`.jks`) |
| `KEYSTORE_PASSWORD` | Keystore මුරපදය |
| `KEY_ALIAS` | `kegallecontacts` |
| `KEY_PASSWORD` | Key මුරපදය |

### Variables (Actions -> Variables tab)
| Variable Name | අගය (Value) |
|---|---|
| `GOOGLE_WEB_CLIENT_ID` | Firebase Google Sign-In Web Client ID (`...apps.googleusercontent.com`) |

### Windows PowerShell මඟින් Keystore Base64 ලබාගැනීම
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\Secure\kegalle-release.jks")) | Set-Clipboard
```

## 3. Release Workflow Permissions
- GitHub Repository -> **Settings -> Actions -> General -> Workflow permissions**:
  - **Read and write permissions** තෝරා **Save** කරන්න.
- මෙය `.github/workflows/release.yml` හට `v*` tag push කළ විට ස්වයංක්‍රීයව Signed APK සහ `.sha256` ගොනුව සමඟ Public GitHub Release නිර්මාණය කිරීමට අවසර ලබා දෙයි.
