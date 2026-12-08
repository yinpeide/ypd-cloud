<#
  run.ps1 - start ypd-cloud on a UTF-8 console (code page 65001).

  You do NOT need this script for normal work:
    plain "mvnw spring-boot:run" / IDEA Run already follows the Windows console
    code page, so Chinese logs and prompts are correct out of the box.

  Use this script only when you want the banner.txt art to render perfectly,
  because the character U+2580 (upper half block) does not exist in CP936.
#>
[CmdletBinding()]
param(
    [string]$Task = 'spring-boot:run'
)

# 1. Switch the console to UTF-8
$null = & chcp.com 65001
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
[Console]::InputEncoding  = [System.Text.UTF8Encoding]::new($false)
$OutputEncoding           = [System.Text.UTF8Encoding]::new($false)

# 2. Sanity check the required credential
if (-not $env:ZHIPUAI_API_KEY) {
    Write-Warning 'ZHIPUAI_API_KEY is not set. Run: $env:ZHIPUAI_API_KEY="your-key"'
}

# 3. Tell the forked app JVM to emit UTF-8 too, so both sides agree
$jvmArgs = '-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -Dlogging.charset.console=UTF-8'

$mvn = if (Test-Path (Join-Path $PSScriptRoot 'mvnw.cmd')) {
    Join-Path $PSScriptRoot 'mvnw.cmd'
} else {
    'mvn'
}

& $mvn $Task "-Dspring-boot.run.jvmArguments=$jvmArgs"
