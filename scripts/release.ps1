# Fabrication du jar livrable (tache C12) : obfuscation, signature, verification.
# A lancer APRES « Maven clean puis package » (qui produit target\tawkit.jar).
#
#   powershell -ExecutionPolicy Bypass -File scripts\release.ps1
#
# Le mot de passe de la cle est demande par jarsigner : il n'est jamais ecrit dans ce script.
# Le texte de ce script est volontairement sans accents (PowerShell les lit mal sans BOM).

param(
    [string]$ProGuardJar = "C:\Users\ASUS\tools\proguard-7.10.0\lib\proguard.jar",
    [string]$Keystore    = "C:\Users\ASUS\tawkit-keys\tawkit-keystore.p12",
    [string]$Alias       = "tawkit",
    [string]$MappingDir  = "C:\Users\ASUS\tawkit-keys\mappings",
    [string]$Version     = "0.1.0",
    [switch]$NoTimestamp
)

$ErrorActionPreference = "Stop"
Set-Location (Split-Path $PSScriptRoot -Parent)   # racine du projet

function Step($text) { Write-Host ""; Write-Host "== $text ==" -ForegroundColor Cyan }
function Check($what) {
    if ($LASTEXITCODE -ne 0) { throw "$what a echoue (code $LASTEXITCODE)." }
}

Step "1/5 Verification des fichiers"
if (-not (Test-Path "target\tawkit.jar")) {
    throw "target\tawkit.jar est absent : lancez d'abord Maven clean puis package."
}
foreach ($f in @("proguard.pro", $ProGuardJar, $Keystore)) {
    if (-not (Test-Path $f)) { throw "Fichier introuvable : $f" }
}

Step "2/5 Obfuscation (ProGuard)"
& java -jar $ProGuardJar '@proguard.pro'
Check "ProGuard"
if (-not (Test-Path "target\tawkit-obf.jar")) { throw "ProGuard n'a pas produit target\tawkit-obf.jar." }

Step "3/5 Copie dans dist"
New-Item -ItemType Directory -Force -Path "dist" | Out-Null
Copy-Item "target\tawkit-obf.jar" "dist\tawkit.jar" -Force

Step "4/5 Signature (le mot de passe de la cle va etre demande)"
$signArgs = @("-keystore", $Keystore, "-storetype", "PKCS12",
              "-digestalg", "SHA-256", "-sigalg", "SHA256withRSA")
if (-not $NoTimestamp) { $signArgs += @("-tsa", "http://timestamp.digicert.com") }
$signArgs += @("dist\tawkit.jar", $Alias)
& jarsigner @signArgs
Check "jarsigner"

Step "5/5 Verification"
$verify = & jarsigner -verify "dist\tawkit.jar" 2>&1 | Out-String
if ($verify -notmatch "jar verified") { throw "La verification de la signature a echoue :`n$verify" }
Write-Host "Signature verifiee." -ForegroundColor Green

# La table de correspondance sert a relire un message d'erreur du jar livre : on la range hors du projet.
New-Item -ItemType Directory -Force -Path $MappingDir | Out-Null
$stamp = Get-Date -Format "yyyyMMdd-HHmm"
$mapping = Join-Path $MappingDir "mapping-$Version-$stamp.txt"
Copy-Item "target\proguard-mapping.txt" $mapping

$hash = (Get-FileHash "dist\tawkit.jar" -Algorithm SHA256).Hash
Write-Host ""
Write-Host "Jar livrable : dist\tawkit.jar" -ForegroundColor Green
Write-Host "SHA-256      : $hash"
Write-Host "Mapping      : $mapping (ne pas livrer)"