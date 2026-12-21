$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Invoke-BuildTool($Tool, [string[]]$Parameters) {
    & $Tool @Parameters
    if ($LASTEXITCODE -ne 0) { throw "$Tool failed ($LASTEXITCODE)" }
}
$work = "build/portable-$([guid]::NewGuid().ToString('N').Substring(0,8))"
$inputDir = "$work/input"
New-Item -ItemType Directory -Path "$inputDir/engine","$work/classes" | Out-Null
$zip = "$work/python.zip"
if (Test-Path build/embed.zip) { Copy-Item build/embed.zip $zip } else { Invoke-WebRequest 'https://www.python.org/ftp/python/3.13.9/python-3.13.9-embed-amd64.zip' -OutFile $zip -UseBasicParsing }
if ((Get-FileHash $zip).Hash -ne '91D828C2DA3A029B41699E918674A0CB379C02CF20DAB9C501306885F837402A') {
    throw 'Unexpected Python archive checksum'
}
Expand-Archive $zip "$inputDir/python"
Set-Content "$inputDir/python/python313._pth" -Encoding ascii -Value 'python313.zip','.','..'
Copy-Item engine/geometry.py,engine/service.py,engine/schema.sql "$inputDir/engine"
Invoke-BuildTool javac @('-encoding','UTF-8','-d',"$work/classes",'src/*.java')
Invoke-BuildTool jar @('--create','--file',"$inputDir/Shtrih.jar",'-C',"$work/classes",'.')
Invoke-BuildTool jlink @('--add-modules','java.desktop,jdk.localedata','--include-locales=en,ru','--strip-debug','--no-header-files','--no-man-pages','--output',"$work/jre")
Invoke-BuildTool jpackage @('--type','app-image','--name','Shtrih','--app-version','1.1.0','--input',$inputDir,'--main-jar','Shtrih.jar','--main-class','Shtrih','--runtime-image',"$work/jre",'--dest',"$work/out")
Copy-Item README.md "$work/out/Shtrih/"
$archive = "$work/Shtrih-Cubes-Windows-x64.zip"
Invoke-BuildTool tar.exe @('-a','-cf',$archive,'-C',"$work/out",'Shtrih')
Get-FileHash $archive | Format-List Path,Hash
