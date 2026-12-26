$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force .tools | Out-Null
foreach($archive in 'build-tools_r35_windows.zip','platform-35_r02.zip','platform-tools-latest-windows.zip'){
    $file=".tools/$archive"
    if(!(Test-Path $file)){
        curl.exe -fsSL --retry 2 "https://dl.google.com/android/repository/$archive" -o "$file.part"
        if($LASTEXITCODE){throw "Download failed: $archive"}
        Move-Item -LiteralPath "$file.part" -Destination $file
    }
    tar.exe -xf $file -C .tools
    if($LASTEXITCODE){throw "Extraction failed: $archive"}
}
curl.exe -fsSL https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o .tools/json.jar
if($LASTEXITCODE){throw 'JSON test dependency unavailable'}
