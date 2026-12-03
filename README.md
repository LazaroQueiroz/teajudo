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
| Início | Feed com busca, curtir, salvar e compartilhar |
| Comunidades | Lista com filtro Todos/Específicos, chat em grupo, chat com profissional |
| Rede de apoio | Mapa com marcadores, filtros ONGs/Clínicas/Escolas, detalhe com Contato (discador) e Rotas (app de mapas) |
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

- Os dados ficam em memória: nada persiste ao fechar o app, e não há servidor. Os chats não
  chegam a outras pessoas.
- Pagamentos (plano Premium e marketplace) são simulados; nenhuma cobrança é feita.
- O mapa é ilustrativo; "Rotas" abre o app de mapas do celular nas coordenadas do local.
- Pessoas, instituições e telefones do conteúdo de demonstração são fictícios.
