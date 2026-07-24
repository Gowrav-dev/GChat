$mavenVersion = "3.9.6"
$url = "https://archive.apache.org/dist/maven/maven-3/$mavenVersion/binaries/apache-maven-$mavenVersion-bin.zip"
$outputZip = "$PSScriptRoot\maven.zip"
$extractDir = "$PSScriptRoot\.maven"

Write-Host "Downloading Maven from $url..."
Invoke-WebRequest -Uri $url -OutFile $outputZip

Write-Host "Extracting Maven to $extractDir..."
if (Test-Path $extractDir) {
    Remove-Item -Recurse -Force $extractDir
}
New-Item -ItemType Directory -Path $extractDir | Out-Null
Expand-Archive -Path $outputZip -DestinationPath $extractDir

Write-Host "Cleaning up ZIP file..."
Remove-Item $outputZip

$mvnPath = "$extractDir\apache-maven-$mavenVersion\bin\mvn.cmd"
Write-Host "Verifying Maven installation..."
if (Test-Path $mvnPath) {
    & $mvnPath -version
    Write-Host "Maven successfully setup at $mvnPath"
} else {
    Write-Error "Maven path not found: $mvnPath"
}
