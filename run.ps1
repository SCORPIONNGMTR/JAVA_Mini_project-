$ErrorActionPreference = 'Stop'

Push-Location -LiteralPath $PSScriptRoot
try {
    if ($env:JAVA_HOME) {
        $java = Join-Path $env:JAVA_HOME 'bin\java.exe'
        $javac = Join-Path $env:JAVA_HOME 'bin\javac.exe'
    } else {
        $java = (Get-Command java.exe -ErrorAction SilentlyContinue).Source
        $javac = (Get-Command javac.exe -ErrorAction SilentlyContinue).Source

        if (!$java -or !$javac -or !(& $javac -version 2>$null)) {
            $oracleJdk = Get-ChildItem (Join-Path $env:ProgramFiles 'Java\latest') -Directory -ErrorAction SilentlyContinue |
                Where-Object { Test-Path (Join-Path $_.FullName 'bin\javac.exe') -PathType Leaf } |
                Select-Object -First 1
            if ($oracleJdk) {
                $java = Join-Path $oracleJdk.FullName 'bin\java.exe'
                $javac = Join-Path $oracleJdk.FullName 'bin\javac.exe'
            }
        }
    }

    if (!$java -or !$javac -or !(Test-Path -LiteralPath $java -PathType Leaf) -or
        !(Test-Path -LiteralPath $javac -PathType Leaf)) {
        throw 'Set JAVA_HOME to a JDK 17 or newer installation, or add its bin directory to PATH.'
    }

    New-Item -ItemType Directory -Force -Path 'out/main' | Out-Null
    $mainSources = Get-ChildItem 'src/main/java' -Recurse -Filter '*.java' -File |
        ForEach-Object { Resolve-Path -LiteralPath $_.FullName -Relative }
    & $javac --release 17 -encoding UTF-8 -d 'out/main' $mainSources
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    Copy-Item -Path 'src/main/resources/*' -Destination 'out/main' -Recurse -Force

    if ($args[0] -eq '--test') {
        New-Item -ItemType Directory -Force -Path 'out/test' | Out-Null
        $testSources = Get-ChildItem 'src/test/java' -Recurse -Filter '*.java' -File |
            ForEach-Object { Resolve-Path -LiteralPath $_.FullName -Relative }
        & $javac --release 17 -encoding UTF-8 -cp 'out/main' -d 'out/test' $testSources
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

        & $java -cp 'out/main;out/test' com.nie.bdms.BdmsTestSuite
    } else {
        & $java -cp 'out/main' com.nie.bdms.Main @args
    }
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
