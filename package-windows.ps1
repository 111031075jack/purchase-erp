$ErrorActionPreference = "Stop"

$projectDirectory = Split-Path -Parent $MyInvocation.MyCommand.Path
$desktopDirectory = [Environment]::GetFolderPath("Desktop")
$packageDestination = Join-Path $desktopDirectory "PurchaseERP-App"
$javaHome = $env:JAVA_HOME

if ([string]::IsNullOrWhiteSpace($javaHome)) {
    $javaHome = "C:\Users\Owner\.jdks\temurin-21.0.12"
}

$jpackage = Join-Path $javaHome "bin\jpackage.exe"
if (-not (Test-Path -LiteralPath $jpackage)) {
    throw "找不到 jpackage.exe，請確認 JAVA_HOME 指向 JDK 21：$javaHome"
}

if (Test-Path -LiteralPath $packageDestination) {
    throw "桌面已存在 $packageDestination。請先將舊版本改名或移走，再重新打包。"
}

$env:JAVA_HOME = $javaHome
$env:JAVA_TOOL_OPTIONS = "-Duser.home=$env:USERPROFILE -Djavax.net.ssl.trustStoreType=Windows-ROOT"

Push-Location $projectDirectory
try {
    & ".\mvnw.cmd" clean package dependency:copy-dependencies `
        "-DincludeScope=runtime" `
        "-DoutputDirectory=target\jpackage-input"
    if ($LASTEXITCODE -ne 0) {
        throw "Maven 建置失敗，尚未產生桌面應用程式。"
    }

    $applicationJar = Get-ChildItem -LiteralPath "target" -Filter "purchase-erp-*.jar" |
        Where-Object { $_.Name -notlike "original-*" } |
        Select-Object -First 1

    if ($null -eq $applicationJar) {
        throw "找不到編譯完成的 purchase-erp JAR。"
    }

    Copy-Item -LiteralPath $applicationJar.FullName `
        -Destination (Join-Path "target\jpackage-input" $applicationJar.Name)

    & $jpackage `
        --type app-image `
        --name "PurchaseERP" `
        --dest $packageDestination `
        --input "target\jpackage-input" `
        --main-jar $applicationJar.Name `
        --main-class "com.company.erp.purchaseerp.Launcher" `
        --vendor "Company" `
        --app-version "1.0.0" `
        --java-options "-Dfile.encoding=UTF-8"

    if ($LASTEXITCODE -ne 0) {
        throw "jpackage 打包失敗。"
    }
} finally {
    Pop-Location
}

$applicationPath = Join-Path $packageDestination "PurchaseERP\PurchaseERP.exe"
Write-Host "打包完成：$applicationPath" -ForegroundColor Green
Write-Host "請保留整個 PurchaseERP 資料夾，不可只複製 exe。"
