# Minhas Trilhas (Avaliação N2)

## Como rodar
1. Android Studio (Koala ou mais novo): **File > Open** na pasta `GerenciadorTrilhas`, e aguarde o Gradle Sync (precisa de internet).
2. Crie a chave do mapa: console.cloud.google.com > crie um projeto > ative **Maps SDK for Android** >
   Credenciais > Criar chave de API. O Google pede uma conta de faturamento no projeto.
3. Cole a chave em `app/src/main/res/values/google_maps_key.xml`.
4. Rode em um celular real (melhor) ou em um emulador com imagem **Google APIs / Google Play**.
5. No emulador: menu "..." > Location > Routes: crie uma rota e dê **Play** para simular o movimento.

Não atualize as bibliotecas mesmo que o Android Studio sugira: versões novas não aceitam SDK 17.

## Roteiro de teste (façam antes da entrega)
- [ ] Trocar para Satélite e conferir o mapa em Registrar e em Visualizar
- [ ] North Up: o norte fica fixo. Course Up: o mapa gira conforme o deslocamento
- [ ] Gravar uma trilha: velocidade, máxima, cronômetro, distância, marcador e círculo
- [ ] Parar, dar nome e salvar; abrir em Consultar
- [ ] Editar nome; apagar uma; apagar por período; apagar todas
- [ ] Tentar voltar durante a gravação (deve pedir confirmação)

## Organização do código (app/src/main/java/br/com/trilhas)
| Arquivo | Responsabilidade |
|---|---|
| MainActivity | Menu |
| ConfiguracaoActivity | Tipo de mapa e navegação |
| RegistrarTrilhaActivity | GPS, mapa ao vivo e gravação |
| ConsultarTrilhasActivity / TrilhaAdapter | Lista, editar, apagar |
| VisualizarTrilhaActivity | Percurso no mapa e dados |
| db/BancoHelper, db/TrilhaDAO | Criação das tabelas e acesso ao SQLite |
| model/ | Trilha e PontoTrilha |
| util/ | Preferências, formatação e ícones |

## Preparação para a arguição
**Onde as configurações ficam?** Em SharedPreferences (`Preferencias`), por serem pares chave/valor simples.

**Como funciona o Course Up?** Em `atualizarMapa`, a câmera recebe `bearing = rumo`. No North Up recebe 0.
O rumo só muda quando há movimento, para o mapa não girar com o usuário parado.

**Por que não há Course Up em Visualizar?** Course Up depende do deslocamento atual; uma trilha gravada
é estática. O tipo de mapa é respeitado.

**De onde vem a posição?** FusedLocationProviderClient, com alta precisão, a cada cerca de 1 s.

**Como são calculados os valores?**
- Instantânea: `getSpeed()` (m/s) x 3,6; sem esse dado, distância / tempo entre leituras.
- Máxima: maior valor entre as leituras válidas durante a gravação.
- Distância: soma de `distanceTo` entre pontos aceitos.
- Média: distância total / duração.

**Por que filtrar leituras?** Parado, o GPS oscila. Ignoramos erro acima de 30 m e deslocamentos abaixo de 3 m.

**O que é o círculo?** Raio igual a `getAccuracy()`, em metros: quanto menor, mais confiável.

**Como é o banco?** `trilha` (1) para `ponto` (N), com chave estrangeira e ON DELETE CASCADE.
A gravação usa uma transação: salva tudo ou nada. O `?` nas consultas evita SQL injection.

**Por que `elapsedRealtime` no cronômetro?** Não muda se o relógio do celular for ajustado.

**Ciclo de vida:** GPS pedido em `onStart` e liberado em `onStop` (se não estiver gravando) e `onDestroy`.
`configChanges` evita recriar a tela e perder a gravação.

**Por que multidex e vetores com support library?** Para funcionar nas versões antigas (minSdk 17).

## Limitações conhecidas
- Mantenha o app aberto durante a gravação (a tela fica ligada). Em segundo plano o Android pode reduzir
  as atualizações; gravar assim exigiria um Foreground Service.
- Se o sistema encerrar o app durante a gravação, a trilha em andamento é perdida.

## Relação com os slides
| Slide | No projeto |
|---|---|
| Roteiro de localização contínua (permissão, cliente, LocationRequest, LocationCallback) | `RegistrarTrilhaActivity`: `onMapReady`, `onCreate`, `iniciarGps` |
| `startLocationUpdates` / `stopLocationUpdates` | `iniciarGps` / `pararGps` |
| `onRequestPermissionsResult` | mesmo método |
| Métodos de `Location` | `tratarPosicao`, `calcularVelocidade`, `atualizarRumo` |
| Marcador, círculo, polilinha, `CameraPosition` | `atualizarMapa`, `desenharPercurso` |
| `setMapType`, `UiSettings` | `Preferencias.aplicarTipoMapa`, `onMapReady` |
| SharedPreferences e SQLiteOpenHelper | `Preferencias`, `BancoHelper` |
| Tabela `waypoints` | tabela `ponto`, ligada à tabela `trilha` |

**Diferença importante:** os slides usam `play-services-location:21.3.0` e `LocationRequest.Builder`.
Essa versão não aceita SDK mínimo 17, então usamos a 18.0.0 com `LocationRequest.create()`, que faz a mesma
configuração (prioridade e intervalo).

**Atenção:** `getBearing()` retorna **graus** (0 a 360), e não radianos como aparece em um slide.
