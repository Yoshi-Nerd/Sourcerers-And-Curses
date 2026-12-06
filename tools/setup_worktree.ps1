<#
.SYNOPSIS
Cria ou atualiza o git worktree paralelo do Claude Code em ..\SorcerersAndCurses-claude.

.EXAMPLE
.\tools\setup_worktree.ps1 -Branch feat/cc-proxima-tarefa
.\tools\setup_worktree.ps1 -Remove
#>
param(
    [string]$Branch = "feat/cc-work",
    [string]$WorktreePath = "",
    [switch]$ForceDirty,
    [switch]$Remove
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($WorktreePath)) {
    $parent = Split-Path -Parent $root
    $WorktreePath = Join-Path $parent "SorcerersAndCurses-claude"
}

Push-Location $root
try {
    if ($Remove) {
        if (Test-Path $WorktreePath) {
            git worktree remove $WorktreePath
            Write-Host "Worktree removido: $WorktreePath"
        } else {
            Write-Host "Nenhum worktree encontrado em $WorktreePath"
        }
        return
    }

    $dirty = git status --porcelain
    if ($dirty -and -not $ForceDirty) {
        Write-Warning "Ha alteracoes nao commitadas na branch atual!"
        Write-Warning "Um git worktree nasce a partir do ultimo COMMIT (HEAD), nao dos arquivos soltos no disco."
        Write-Host "Faca um commit checkpoint primeiro (ex.: git add -A; git commit -m 'checkpoint') e rode este script novamente."
        Write-Host "Ou passe -ForceDirty se quiser criar a partir do HEAD atual mesmo assim."
        exit 1
    }

    if (Test-Path $WorktreePath) {
        Write-Host "Worktree ja existe em $WorktreePath. Trocando/criando branch '$Branch'..."
        Push-Location $WorktreePath
        try {
            $branchExists = git show-ref --verify --quiet "refs/heads/$Branch"; $exists = ($LASTEXITCODE -eq 0)
            if ($exists) {
                git checkout $Branch
            } else {
                git checkout -b $Branch main
            }
        } finally {
            Pop-Location
        }
    } else {
        $branchExists = git show-ref --verify --quiet "refs/heads/$Branch"; $exists = ($LASTEXITCODE -eq 0)
        if ($exists) {
            git worktree add $WorktreePath $Branch
        } else {
            git worktree add -b $Branch $WorktreePath
        }
    }

    Write-Host ""
    Write-Host "Worktree pronto para o Claude Code:"
    Write-Host "  Pasta : $WorktreePath"
    Write-Host "  Branch: $Branch"
    Write-Host "Abra o Claude Code nessa pasta enquanto o Antigravity trabalha em $root."
} finally {
    Pop-Location
}
