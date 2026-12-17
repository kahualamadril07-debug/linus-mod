# Linus: The Observer

Mod de terror psicológico para **Minecraft Java 1.20.1 + Fabric**, compilado para **Java 17**. Foi escolhida essa combinação por ser estável e permitir uma implementação pequena, server-authoritative e compatível com mundos existentes.

Linus é uma entidade humanoide branca, com sorriso permanente e olhos escuros. Ele não surge em ciclos noturnos fixos: um diretor de eventos controla pausas, encontros e falsos sinais sonoros. O código não usa serviço de IA externo.

## Recursos implementados

- Entidade registrada no servidor, atributos próprios e renderer/modelo humanoide customizado.
- Textura pixel-art 64×64 própria e animação de caminhada discreta, pausas e micro-irregularidade visual.
- Máquina de estados server-side: observar, seguir, recuar, perseguir, imitar e sair.
- Visão/linha de visão, pathfinding do Minecraft para seguir ou perseguir, perda de visão e limites de distância/tempo.
- Diretor de eventos de baixa frequência: observador distante, passos e mineração falsos, acompanhante, imitação, interferência em portas/luzes e perseguição rara.
- Efeitos sonoros originais em Ogg/Vorbis (passo, sussurro e risada); eventos sonoros posicionais, com distância e volume ajustáveis.
- Memória persistente por jogador no PersistentState do overworld: tempo de partida, sono/posição de cama, exploração subterrânea, fuga, agressões e tendência a ignorar Linus. Esses dados influenciam progressão, distância e seleção de estados.
- Lógica autoritativa no servidor: em multiplayer, o servidor cria e movimenta a entidade; não existe spawn independente no cliente.
- Configuração JSON atualizável sem reinstalar. Destruição é desligada por padrão; quando habilitada, só remove blocos incluídos em `linus:erasable_lights` (tochas comuns e de almas por padrão).

A versão prioriza um loop funcional e seguro. Linus **não** abre baús, não coloca blocos, não destrói construções de forma geral e não possui animação de sentar. A interação com portas e a remoção da whitelist de luzes são deliberadamente limitadas para não apagar progresso.

## Requisitos

- Minecraft Java Edition 1.20.1
- Fabric Loader 0.15.0 ou superior
- Fabric API 0.92.2+1.20.1 (o Gradle resolve automaticamente ao compilar)
- Java/JDK 17 para compilar; Java 17 ou superior para executar essa versão do Minecraft

## Compilar

Na raiz do projeto:

```sh
./gradlew build
```

No Windows: `gradlew.bat build`. O artefato final será criado em `build/libs/linus-1.0.0.jar`.

Para iniciar um cliente de desenvolvimento: `./gradlew runClient`.

## Instalação

1. Instale o Fabric Loader para Minecraft 1.20.1.
2. Instale a versão correspondente do Fabric API.
3. Copie `build/libs/linus-1.0.0.jar` para a pasta `mods` do perfil Fabric.
4. Inicie o jogo. Linus começa de forma discreta; não há mensagem/indicador de proximidade.

## Configuração e comandos

Na primeira execução é criado `config/linus.json` na pasta da instância. Edite os valores e rode `/linus reload` para recarregar sem reinstalar (requer permissão de operador). Para mudanças imediatas mais comuns:

- `/linus status`
- `/linus enabled true|false`
- `/linus frequency 0..3` — frequência global dos eventos (1 é padrão)
- `/linus aggression 0..1`
- `/linus chase 0..1`

Outras opções ficam no JSON: `soundIntensity`, `psychologicalDifficulty`, `blockDestruction`, `appearInStructures`, `stalking`, `mimicry`, `ambientEvents`, `pursuit` e `doorAndLightInterference`. `blockDestruction` começa como `false`. Para mudar os blocos seguros, edite `src/main/resources/data/linus/tags/blocks/erasable_lights.json` e recompile.

## Estrutura

```text
src/main/java/dev/linus/
  LinusMod.java                 inicialização, comandos e eventos de tick
  LinusClient.java              renderer client-side
  config/LinusConfig.java       configuração JSON live-reload
  entity/LinusEntity.java       estados e lógica da entidade
  entity/LinusModel.java        geometria e animação
  entity/LinusRenderer.java     renderização/textura
  registry/LinusRegistry.java   registro da entidade e sons
  world/LinusDirector.java      agenda de eventos, spawns e interferências
  world/LinusMemory.java        memória persistente por jogador
src/main/resources/assets/linus/
  textures/entity/linus.png
  sounds/*.ogg
  sounds.json
src/main/resources/data/linus/tags/blocks/erasable_lights.json
```

## Observações técnicas

O jogo usa o pathfinder padrão de `PathAwareEntity`; as decisões e spawns são feitos pelo servidor. O diretor roda em amostragens de 1 segundo e só procura entidades numa região próxima dos jogadores, para evitar trabalho por bloco ou por frame. A memória é salva no mundo e os contadores são marcados para persistência em intervalos, sem gravar a cada tick. Não há HUD, barra de vida ou alerta de proximidade.
