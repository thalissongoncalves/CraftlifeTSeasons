# CraftlifeTSeasons

Plugin que executa uma lista de comandos no console toda vez que a estacao
do CustomCrops muda. So roda uma vez por transicao, e persiste o estado
em disco pra sobreviver a reinicios do servidor.


## Requisitos

- Paper 1.20+ (testado em 1.21)
- Java 17+
- PlaceholderAPI (obrigatorio)
- CustomCrops (opcional, mas sem ele o plugin nao tem o que monitorar)


## Instalacao

1. Copie `CraftlifeTSeasons-1.0.0.jar` pra pasta `plugins/` do servidor.
2. Inicie o servidor uma vez pra ele gerar os arquivos de configuracao
   em `plugins/CraftlifeTSeasons/`.
3. Edite `plugins/CraftlifeTSeasons/config.yml` (detalhes abaixo).
4. Use `/cts reload` no jogo ou reinicie o servidor pra aplicar.


## Configuracao

O `config.yml` tem 4 secoes principais:

```yaml
check-interval-seconds: 300   # de quanto em quanto tempo checa a estacao
execute-on-first-run: false   # se executa os comandos no primeiro boot
debug: false                  # log extra por verificacao
world: world                  # nome do mundo (level-name do server.properties)
```

E uma secao `seasons:` com os comandos pra cada estacao. Use os nomes
em portugues como chave: `verao`, `primavera`, `outono`, `inverno`.

Exemplo:

```yaml
seasons:
  verao:
    - "lp group default permission set shop.verao true"
    - "broadcast O Verao chegou!"
```

Os comandos rodam como console, em ordem, **uma unica vez** quando a
estacao muda. Mantenha tudo idempotente (use `set` em vez de `add`):
em caso de queda do servidor durante uma transicao, a lista pode ser
re-executada no proximo boot.


## Comandos

Todos exigem a permissao `craftlifetseasons.admin` (default: op).

| Comando | O que faz |
|---|---|
| `/cts status` | Mostra a estacao atual, ETA da proxima verificacao e ultima transicao |
| `/cts check` | Le a estacao agora e mostra ao sender, sem executar nada |
| `/cts reload` | Recarrega o config.yml sem reiniciar o servidor |
| `/cts force <estacao>` | Forca uma transicao manual (ex: `/cts force verao`) |

`cts` e alias de `craftlifetseasons`. Tambem aceita `tseasons`.


## Como funciona

A cada N segundos (configuravel) o plugin le a placeholder
`%customcrops_season_<mundo>%` do PlaceholderAPI. Se o valor mudou em
relacao ao ultimo conhecido, dispara os comandos da estacao nova e
salva o novo estado em `plugins/CraftlifeTSeasons/state.yml`.

A leitura roda em thread async (nao trava o servidor). A execucao dos
comandos roda na main thread (exigencia do Bukkit).

Se o servidor estiver desligado quando uma transicao ocorrer, o plugin
detecta no proximo boot comparando o `state.yml` com a estacao real e
executa a transicao perdida.


## Solucao de problemas

**`/cts check` retorna "Nao foi possivel ler a estacao..."**
A placeholder do CustomCrops nao esta respondendo. Cheque:
- CustomCrops esta instalado e carregado? (`/plugins`)
- O nome do mundo no `config.yml` bate com o `level-name` do
  `server.properties`? (`/cts status` mostra qual mundo o plugin esta usando)
- `/papi list` mostra a expansao `customcrops`?

**Os comandos da estacao nao estao rodando**
- Confira se a lista de comandos da estacao em questao nao esta vazia.
- Veja o log do console: o plugin loga toda transicao com
  `Transicao X -> Y (N comandos executados)`.
- Comandos de plugins nao instalados aparecem como `Unknown command`
  no console. E o Bukkit avisando, nao o nosso plugin.

**O servidor ficou parado durante uma estacao e nada aconteceu na volta**
Comportamento esperado: a transicao perdida e detectada e executada
~5 segundos depois do boot. Confira o log.


## Estrutura de arquivos

```
plugins/CraftlifeTSeasons/
├── config.yml     # configuracao editavel
└── state.yml      # ultima estacao registrada (nao editar a mao em
                   #  producao - existe pra o plugin sobreviver a reboots)
```
