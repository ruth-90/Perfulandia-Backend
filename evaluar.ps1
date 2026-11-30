param([ValidateSet('iniciar','estado','detener','pruebas-react')][string]$Accion='iniciar')
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$archivo = Join-Path $PSScriptRoot '.env.evaluacion'
if (!(Test-Path -LiteralPath $archivo)) {
    $bytes = New-Object byte[] 48
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    "PERFULANDIA_JWT_SECRET=$([Convert]::ToBase64String($bytes))" | Set-Content -LiteralPath $archivo -Encoding ASCII
}
$env:SPRING_PROFILES_ACTIVE = 'dev'
$env:GATEWAY_BIND_ADDRESS = '127.0.0.1'
if (Test-Path -LiteralPath '../Perfulandia-React/package-lock.json') {
    $env:FRONTEND_CONTEXT = '../Perfulandia-React'
} else {
    # Sin la carpeta hermana, descargar la revision publica de React usada en la entrega.
    $revision = 'cd1b12b722f4042cd7887c85db93d7e907d4182c'
    $destino = Join-Path $PSScriptRoot '.frontend'
    $carpeta = Join-Path $destino "Perfulandia-React-$revision"
    if (!(Test-Path -LiteralPath (Join-Path $carpeta 'package-lock.json'))) {
        New-Item -ItemType Directory -Force -Path $destino | Out-Null
        $zip = Join-Path $destino 'react.zip'
        Write-Host 'Descargando el frontend Perfulandia-React desde GitHub...'
        [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
        Invoke-WebRequest "https://github.com/ruth-90/Perfulandia-React/archive/$revision.zip" -OutFile $zip -UseBasicParsing
        Expand-Archive -LiteralPath $zip -DestinationPath $destino -Force
        Remove-Item -LiteralPath $zip
    }
    $env:FRONTEND_CONTEXT = $carpeta
}
$opciones = @('compose','--env-file',$archivo,'-p','perfulandia-evaluacion','-f','compose.yaml','-f','compose.evaluacion.yaml')
switch ($Accion) {
    'estado' { docker @opciones ps }
    'detener' { docker @opciones stop }
    'pruebas-react' { docker @opciones exec -T frontend npm run test:run -- --maxWorkers=1 --testTimeout=20000 }
    'iniciar' {
        docker @opciones up -d --build
        if ($LASTEXITCODE) { exit $LASTEXITCODE }
        $limite = (Get-Date).AddMinutes(4)
        do {
            try {
                $null = Invoke-RestMethod 'http://localhost:8080/api/v1/productos' -TimeoutSec 5
                $body = @{correo='camila.rojas.demo@duoc.cl';password='ClienteDemo26'} | ConvertTo-Json
                $null = Invoke-RestMethod 'http://localhost:8080/api/v1/auth/login' -Method Post -ContentType 'application/json' -Body $body -TimeoutSec 5
                Write-Host 'Tienda disponible en http://localhost:5173/login'
                exit 0
            } catch { Start-Sleep -Seconds 3 }
        } while ((Get-Date) -lt $limite)
        throw 'El Gateway no pudo completar la consulta de productos o el login. Revisa docker compose -p perfulandia-evaluacion logs --tail 50.'
    }
}
exit $LASTEXITCODE
