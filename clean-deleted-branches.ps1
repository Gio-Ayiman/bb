#Requires -Version 5.1
param(
  [string[]]$Protected = @('main','master','dev','develop'),
  [string]$Remote = 'origin'
)

# Vérifie qu'on est dans un dépôt Git
git rev-parse --is-inside-work-tree *> $null
if ($LASTEXITCODE -ne 0) {
  Write-Error "Ce dossier n'est pas un dépôt Git."
  exit 1
}

# Récupération des dernières infos du remote (avec prune)
git fetch $Remote -p

# Branche courante
$current = (git rev-parse --abbrev-ref HEAD).Trim()

# Liste des branches locales
$branches = git for-each-ref --format="%(refname:short)" refs/heads/ |
  ForEach-Object { $_.Trim() } | Where-Object { $_ }

foreach ($branch in $branches) {
  # Branche protégée ?
  if ($Protected -contains $branch) {
    Write-Host "🚫 Branche protégée, non supprimée : $branch"
    continue
  }

  # Évite la branche courante
  if ($branch -eq $current) {
    Write-Host "⏭️ Branche courante, ignorée : $branch"
    continue
  }

  # Existe encore sur le remote ?
  git show-ref --verify --quiet "refs/remotes/$Remote/$branch"
  $remoteExists = ($LASTEXITCODE -eq 0)

  if (-not $remoteExists) {
    Write-Host "🗑️ Suppression de la branche locale : $branch"
    git branch -d -- "$branch" 2>$null
    if ($LASTEXITCODE -ne 0) {
      git branch -D -- "$branch"
    }
  }
}
