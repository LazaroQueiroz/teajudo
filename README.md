# TEAjudo

App Android de apoio a pais, tutores e cuidadores de crianças com Transtorno do Espectro Autista (TEA).
Reúne um feed de conteúdo de profissionais, comunidades e chats, uma rede de apoio com ONGs, clínicas
e escolas próximas, perfis de profissionais com marketplace e planos de assinatura.

O projeto foi selecionado para a semana imersiva da 13ª edição do
[Campus Mobile](https://www.institutoclaro.org.br/nossas-novidades/conheca-os-projetos-selecionados-para-a-13a-edicao-do-campus-mobile/)
(Instituto Claro, fev/2025), na categoria Saúde. Este repositório implementa, em Kotlin, o protótipo
de alta fidelidade desenhado no Figma para o concurso.

## Telas

Todas as 21 telas do protótipo estão implementadas e navegáveis:

| Fluxo | Telas |
| --- | --- |
| Entrada | Landing, escolha de perfil (família ou profissional), cadastro, login, configurações |
| Início | Feed com busca, publicação aberta com comentários, curtir, salvar e compartilhar |
| Comunidades | Lista com filtro Todos/Específicos, chat em grupo, chat com profissional |
| Rede de apoio | Mapa do OpenStreetMap com marcadores, filtros por tipo e distância, detalhe com Contato (discador) e Rotas (app de mapas) |
| Conta | Menu lateral, perfil do usuário, perfil do profissional, marketplace, detalhe de produto, planos |

## Arquitetura

```
app/src/main/java/app/teajudo/
├── MainActivity.kt      navegação (Navigation Compose) e menu lateral
├── data/
│   ├── Models.kt        entidades: usuário, post, chat, local, profissional, produto
│   ├── TeaRepository.kt regras: cadastro/login, busca, filtros, envio de mensagem, assinatura
│   └── Seed.kt          conteúdo de demonstração (fictício)
└── ui/                  telas em Jetpack Compose + componentes visuais do Figma
```

As telas leem o estado do `TeaRepository`, que usa estado observável do Compose. As regras ficam
no repositório, sem dependência de Android, e são cobertas por testes unitários em JUnit
(`app/src/test`).

## Como rodar

Requisitos: JDK 17 e Android SDK 35.

```sh
./gradlew testDebugUnitTest   # testes
./gradlew installDebug        # instala no celular conectado via USB
```

Conta de demonstração: `demo@teajudo.app` / `teajudo123`. Também dá para criar uma conta nova.
O CI (GitHub Actions) roda testes e lint e publica o APK de debug como artefato a cada push.

## Limitações conhecidas

- Os dados do app ficam em memória: nada persiste ao fechar, e os chats não chegam a outras pessoas.
  Há um protótipo de API em [`server/`](server/README.md), que o app ainda não consome.
- Pagamentos (plano Premium e marketplace) são simulados; nenhuma cobrança é feita.
- O mapa precisa de internet; as distâncias são medidas do centro de Campina Grande, não do GPS.
- Pessoas e conversas de demonstração são fictícias. Os locais de apoio são instituições reais, com dados de fontes
  públicas (dez/2026) que precisam ser confirmados.
