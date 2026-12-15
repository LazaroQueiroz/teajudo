# TEAjudo

App Android de apoio a pais, tutores e cuidadores de crianças com Transtorno do Espectro Autista (TEA).
Reúne um feed de conteúdo de profissionais, comunidades e chats, uma rede de apoio com ONGs, clínicas
e escolas próximas, perfis de profissionais com marketplace e planos de assinatura.

O projeto foi selecionado para a semana imersiva da 13ª edição do
[Campus Mobile](https://www.institutoclaro.org.br/nossas-novidades/conheca-os-projetos-selecionados-para-a-13a-edicao-do-campus-mobile/)
(Instituto Claro, fev/2025), na categoria Saúde. Este repositório tem o app Android (Kotlin), baseado no
protótipo do Figma feito para o concurso, e a API que o atende.

## O que o app faz

| Fluxo | Funções |
| --- | --- |
| Entrada | Cadastro com aceite e 18+, login, sessão que continua ao reabrir |
| Início | Feed com busca, publicação com comentários, curtir, salvar, compartilhar; profissional verificado publica |
| Comunidades | Entrar e sair de grupos, conversa com profissional, denunciar e bloquear |
| Rede de apoio | Mapa do OpenStreetMap, filtros, Contato e Rotas |
| Conta | Salvos, registro profissional, excluir conta; Premium aparece como "em breve" |

## Arquitetura

```
contract/openapi.yaml   contrato da API: fonte da verdade para app e servidor
app/   Android, um módulo
  model/                entidades
  data/                 repositórios (interface + implementação)
    remote/             Retrofit, renovação de token, erros
    local/              cache Room, apagado no logout
    auth/               tokens cifrados com o Android Keystore
  ui/<área>/            Compose + ViewModel com StateFlow
server/  FastAPI + PostgreSQL, migrações, papéis de banco, CLI de moderação
```

Telas falam só com ViewModels, e ViewModels só com interfaces de repositório. As regras de permissão
ficam no servidor, porque o app não é confiável. Detalhes do servidor em [`server/README.md`](server/README.md).

## Como rodar

Requisitos: JDK 17, Android SDK 36 e Docker.

```sh
# 1. servidor (veja server/README.md: senhas no .env, APP_ENV=development para os dados de demonstração)
cd server && docker compose up -d --build --wait db api
docker compose exec api python -m teajudo.admin seed-demo
cd ..

# 2. app no celular conectado por USB
adb reverse tcp:8001 tcp:8001
./gradlew installDebug

# testes do app
./gradlew testDebugUnitTest
```

Conta de demonstração (só com `seed-demo`): `demo@teajudo.app` / `teajudo123`.

Release: `./gradlew assembleRelease -Pteajudo.releaseApiUrl=https://SEU_DOMINIO/v1/`, com a chave definida em
`teajudo.keystore`, `teajudo.keystorePassword`, `teajudo.keyAlias` e `teajudo.keyPassword`
(sem elas, o APK sai assinado com a chave de debug e não serve para a loja).

O CI roda em pull requests e em pushes para a `main`: testes, lint e APKs do app; lint, testes e imagem do servidor.

## O que falta para lançar

- Termos de uso e política de privacidade, base legal (LGPD, arts. 11 e 14) e encarregado.
- Domínio, hospedagem com TLS, backup agendado fora do servidor e chave de assinatura.
- Moderadores com prazo de resposta e conferência de registros profissionais.
- Sem notificações push, verificação de e-mail, troca de senha, pagamentos nem tempo real no chat.
- O mapa usa a biblioteca osmdroid, hoje arquivada, e os servidores públicos do OpenStreetMap; trocar antes de crescer.
- Os locais de apoio são instituições reais, com dados de fontes públicas (dez/2026) a confirmar.
