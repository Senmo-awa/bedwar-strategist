param(
    [string]$Version = "1.0.0"
)

$ErrorActionPreference = "Stop"
$Versions = @("1.21.8", "1.21.9", "1.21.10", "1.21.11", "26.1.2", "26.2", "26.3", "26.4.1")
$Root = Split-Path -Parent $PSScriptRoot

foreach ($v in $Versions) {
    Write-Host "===== Building Minecraft $v (mod $Version) ====="
    Push-Location (Join-Path $Root "versions\$v")
    try {
        & .\gradlew.bat test build "-Poverride_version=$Version" --console=plain
        if ($LASTEXITCODE -ne 0) {
            throw "Gradle build failed for $v"
        }
    }
    finally {
        Pop-Location
    }

    $jar = Join-Path $Root "versions\$v\build\libs\$v\bedwar-strategist-$Version.jar"
    if (-not (Test-Path $jar)) {
        $jar = Join-Path $Root "versions\$v\build\libs\bedwar-strategist-$Version.jar"
    }
    if (-not (Test-Path $jar)) {
        throw "Missing build output: $jar"
    }
    $dist = Join-Path $Root "dist"
    New-Item -ItemType Directory -Force -Path $dist | Out-Null
    Copy-Item -Force $jar (Join-Path $dist "bedwar-strategist-$Version+mc$v.jar")
}

$checksums = Get-ChildItem (Join-Path $Root "dist") -Filter "*.jar" | ForEach-Object {
    $hash = (Get-FileHash $_.FullName -Algorithm SHA256).Hash.ToLower()
    "$hash  $($_.Name)"
}
Set-Content -Encoding ascii (Join-Path $Root "dist\SHA256SUMS.txt") ($checksums -join "`n")
Write-Host "完成：$Root\dist"
