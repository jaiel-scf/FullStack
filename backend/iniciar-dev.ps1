$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    $branch = git branch --show-current
    if ($LASTEXITCODE -ne 0 -or $branch -ne 'feature/sia-institucional') {
        throw 'Execute somente na branch feature/sia-institucional.'
    }
    & .\mvnw.cmd -DskipTests package
    if ($LASTEXITCODE -ne 0) { throw 'Falha no build.' }
    $jar = Get-ChildItem "$HOME\.m2\repository\org\postgresql\postgresql" -Recurse -Filter 'postgresql-42.7.13.jar' | Select-Object -First 1
    if (-not $jar) { throw 'Driver JDBC PostgreSQL nao encontrado.' }
    & java --class-path $jar.FullName IniciarDev.java
    if ($LASTEXITCODE -ne 0) { throw 'Backend DEV encerrou com erro. Confira o log em target/startup-dev.log.' }
} finally {
    Pop-Location
}
