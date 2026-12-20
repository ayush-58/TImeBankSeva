# TimeBank Seva - Java Swing Desktop GUI Launcher (PowerShell)
$ErrorActionPreference = "Stop"

$javaExe = "C:\Program Files\Java\jdk-27.0.1.0.3\bin\java.exe"
$jarPath = Join-Path $PSScriptRoot "target\timebank-seva-1.0.0.jar"

if (-not (Test-Path $jarPath)) {
    Write-Host "Building TimeBank Seva JAR first..." -ForegroundColor Yellow
    $env:JAVA_HOME = "C:\Program Files\Java\jdk-27.0.1.0.3"
    & "$env:USERPROFILE\.maven\apache-maven-3.9.9\bin\mvn.cmd" package -DskipTests
}

if (-not $env:DB_URL) {
    $env:DB_URL = "jdbc:mysql://localhost:3306/timebank_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
}
if (-not $env:DB_USERNAME) {
    $env:DB_USERNAME = "root"
}
if (-not $env:DB_PASSWORD) {
    $sec = Read-Host "Enter MySQL password for '$($env:DB_USERNAME)'" -AsSecureString
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
    $env:DB_PASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
}

Write-Host "Launching TimeBank Seva Swing Desktop GUI (Pure JDBC)..." -ForegroundColor Green
& $javaExe -cp $jarPath "-Dloader.main=com.timebankseva.gui.TimeBankSwingApp" org.springframework.boot.loader.launch.PropertiesLauncher
