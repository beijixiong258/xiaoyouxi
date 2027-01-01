#requires -Version 7.0
[CmdletBinding()]
param([switch]$Rebuild)

$ErrorActionPreference = 'Stop'
$project = $PSScriptRoot
$artifact = 'xiaoyouxi'
$server = [xml](Get-Content -LiteralPath (Join-Path $project 'pom.xml') -Raw)
$jarName = "$artifact-$($server.project.version).jar"
# 运行数据和可重新生成的构建缓存分开。桌面源码目录不产生 target、dist 或数据库。
$data = Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) $artifact
$cache = Join-Path ([IO.Path]::GetTempPath()) "$artifact-local-build"
$web = Join-Path $cache 'web'
$jar = Join-Path $cache "target\$jarName"
$source = @('pom.xml','src','web\src','web\public','web\index.html','web\tsconfig.json',
            'web\vite.config.ts','web\package.json','web\package-lock.json')
$sourceFiles = foreach ($item in $source) {
    Get-ChildItem -LiteralPath (Join-Path $project $item) -File -Recurse
}
$recent = $sourceFiles | Sort-Object LastWriteTimeUtc -Descending | Select-Object -First 1

if ($Rebuild -or !(Test-Path -LiteralPath $jar) -or $recent.LastWriteTimeUtc -gt (Get-Item -LiteralPath $jar).LastWriteTimeUtc) {
    # 每轮使用独立的源码快照，删除过的旧类或页面不会混入发布包。
    $cache = Join-Path ([IO.Path]::GetTempPath()) ("xiaoyouxi-build-" + [guid]::NewGuid().ToString('N'))
    $web = Join-Path $cache 'web'
    [void][IO.Directory]::CreateDirectory($web)
    foreach ($item in $source) {
        $dest = if ($item.StartsWith('web\')) { $web } else { $cache }
        Copy-Item -LiteralPath (Join-Path $project $item) -Destination $dest -Recurse
    }
    Push-Location -LiteralPath $web
    try {
        & npm.cmd ci --no-audit --no-fund
        if ($LASTEXITCODE) { throw '前端依赖安装失败' }
        & npm.cmd run build
        if ($LASTEXITCODE) { throw '前端构建失败' }
        Set-Location -LiteralPath $cache
        & mvn.cmd -B -ntp -DskipTests package
        if ($LASTEXITCODE) { throw '后端构建失败' }
        [void][IO.Directory]::CreateDirectory((Split-Path -LiteralPath $jar))
        Copy-Item -LiteralPath (Join-Path $cache "target\$jarName") -Destination $jar -Force
    } finally {
        Pop-Location
    }
}

$database = if ($env:GAME_DATABASE) { [IO.Path]::GetFullPath($env:GAME_DATABASE, $PWD.Path) }
            else { Join-Path $data 'xiaoyouxi.db' }
[void][IO.Directory]::CreateDirectory((Split-Path -LiteralPath $database))
$port = if ($env:GAME_PORT) { [int]$env:GAME_PORT } else { 8080 }
$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' }
        else { (Get-Command java.exe -CommandType Application | Select-Object -First 1).Source }

# 只将密码传给本次 Java 进程。运行后不保存明文，也不把密码写入参数。
$run = [Diagnostics.ProcessStartInfo]::new()
$run.FileName = $java
$run.UseShellExecute = $false
$run.WorkingDirectory = Split-Path -LiteralPath $database
$run.ArgumentList.Add('-Dfile.encoding=UTF-8')
$run.ArgumentList.Add('-jar')
$run.ArgumentList.Add($jar)
$run.Environment['GAME_DATABASE'] = $database
$run.Environment['GAME_BIND'] = '127.0.0.1'
if (!$env:GAME_ADMIN_PASSWORD) {
    if (!(Test-Path -LiteralPath $database)) {
        $password = Read-Host '首次运行，请设置楼长密码（8 到 64 个字符，最多 72 字节）' -MaskInput
        if ([string]::IsNullOrWhiteSpace($password) -or $password.Length -lt 8 -or $password.Length -gt 64 -or
            [Text.Encoding]::UTF8.GetByteCount($password) -gt 72) {
            throw '密码不符合长度要求'
        }
        $run.Environment['GAME_ADMIN_PASSWORD'] = $password
        $password = $null
    }
}
Write-Host "本机启动完成后，请在浏览器打开 http://127.0.0.1:$port/ ，按 Ctrl+C 停止。"
Write-Host "存档位置 $database"
$process = [Diagnostics.Process]::Start($run)
$run.Environment.Remove('GAME_ADMIN_PASSWORD') | Out-Null
try {
    $process.WaitForExit()
    if ($process.ExitCode) { throw "服务启动或运行失败，退出码 $($process.ExitCode)" }
} finally {
    if (!$process.HasExited) { $process.Kill() }
    $process.Dispose()
}
