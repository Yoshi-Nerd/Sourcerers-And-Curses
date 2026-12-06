<#
.SYNOPSIS
Sincroniza o bloco compartilhado entre CLAUDE.md e GEMINI.md e as skills entre .claude/skills e .agents/skills.

.EXAMPLE
.\tools\sync_agents.ps1
.\tools\sync_agents.ps1 -From claude
.\tools\sync_agents.ps1 -From gemini
#>
param(
    [ValidateSet("auto", "claude", "gemini")]
    [string]$From = "auto"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$claudeFile = Join-Path $root "CLAUDE.md"
$geminiFile = Join-Path $root "GEMINI.md"

if (-not (Test-Path $claudeFile) -or -not (Test-Path $geminiFile)) {
    throw "CLAUDE.md ou GEMINI.md nao encontrado em $root"
}

if ($From -eq "auto") {
    $claudeTime = (Get-Item $claudeFile).LastWriteTimeUtc
    $geminiTime = (Get-Item $geminiFile).LastWriteTimeUtc
    if ($claudeTime -ge $geminiTime) {
        $From = "claude"
    } else {
        $From = "gemini"
    }
}

$srcFile = if ($From -eq "claude") { $claudeFile } else { $geminiFile }
$dstFile = if ($From -eq "claude") { $geminiFile } else { $claudeFile }

$srcText = [System.IO.File]::ReadAllText($srcFile, [System.Text.UTF8Encoding]::new($false))
$dstText = [System.IO.File]::ReadAllText($dstFile, [System.Text.UTF8Encoding]::new($false))

$pattern = '(?s)<!-- SHARED:START -->.*?<!-- SHARED:END -->'
$srcMatch = [regex]::Match($srcText, $pattern)
$dstMatch = [regex]::Match($dstText, $pattern)

if (-not $srcMatch.Success -or -not $dstMatch.Success) {
    throw "Marcadores <!-- SHARED:START --> / <!-- SHARED:END --> nao encontrados em ambos os arquivos."
}

$useCrlf = $dstText.Contains("`r`n")
$sharedBlock = $srcMatch.Value -replace "`r`n", "`n"
if ($useCrlf) {
    $sharedBlock = $sharedBlock -replace "`n", "`r`n"
}

$updated = [regex]::Replace($dstText, $pattern, [System.Text.RegularExpressions.MatchEvaluator]{ param($m) $sharedBlock }, 1)
if ($updated -ne $dstText) {
    [System.IO.File]::WriteAllText($dstFile, $updated, [System.Text.UTF8Encoding]::new($false))
    Write-Host "Sincronizado bloco SHARED: $(Split-Path -Leaf $srcFile) -> $(Split-Path -Leaf $dstFile)"
} else {
    Write-Host "Bloco SHARED ja estava sincronizado."
}

# Sincroniza skills (nao mexe em agents/ porque o frontmatter e especifico de cada ferramenta)
$srcSkills = Join-Path $root ($(if ($From -eq "claude") { ".claude\skills" } else { ".agents\skills" }))
$dstSkills = Join-Path $root ($(if ($From -eq "claude") { ".agents\skills" } else { ".claude\skills" }))

if (Test-Path $srcSkills) {
    Get-ChildItem -Path $srcSkills -Recurse -File | ForEach-Object {
        $rel = $_.FullName.Substring($srcSkills.Length).TrimStart('\', '/')
        $target = Join-Path $dstSkills $rel
        $targetDir = Split-Path -Parent $target
        if (-not (Test-Path $targetDir)) {
            New-Item -ItemType Directory -Path $targetDir -Force | Out-Null
        }
        $srcBytes = [System.IO.File]::ReadAllBytes($_.FullName)
        $needsCopy = (-not (Test-Path $target)) -or (-not [System.Linq.Enumerable]::SequenceEqual($srcBytes, [System.IO.File]::ReadAllBytes($target)))
        if ($needsCopy) {
            Copy-Item -Path $_.FullName -Destination $target -Force
            Write-Host "Skill sincronizada: $rel ($From -> destino)"
        }
    }
}

Write-Host "Concluido (origem: $From)."
