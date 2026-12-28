Set-Location $PSScriptRoot
New-Item -Type Directory -Force build/test | Out-Null
javac -encoding UTF-8 --release 8 -cp .tools/json.jar -d build/test src/Course.java src/FollowPolicy.java tests/Check.java
if($LASTEXITCODE){throw 'Compilation failed'}
java "-Dfile.encoding=UTF-8" -cp "build/test;.tools/json.jar" cn.huangzhenyang.biliprogress.Check @args
if($LASTEXITCODE){throw 'Tests failed'}
