"""Pessoas, publicações e conversas fictícias para desenvolvimento. Senha de todas: teajudo123."""

import sys
from uuid import uuid4

from . import config
from .security import hash_password

# (chave, nome, ocupação, e-mail, papel, especialidade, conselho, verificado)
USERS = [
    ("matheus", "Matheus Andrade", "Pai", "demo@teajudo.app", "family", None, None, False),
    ("helena", "Helena Prado", "Médica pediatra", "helena@teajudo.app", "professional", "Médica Pediatra", "CRM", True),
    ("laura", "Laura Mendes", "Pedagoga", "laura@teajudo.app", "professional", "Pedagoga", "MEC", True),
    (
        "giovanni",
        "Giovanni Rocha",
        "Neuropediatra",
        "giovanni@teajudo.app",
        "professional",
        "Neuropediatra",
        "CRM",
        True,
    ),
    ("gabriel", "Gabriel Souza", "Psicólogo", "gabriel@teajudo.app", "professional", "Psicólogo", "CRP", False),
    ("julia", "Júlia Santos", "Mãe", "julia@teajudo.app", "family", None, None, False),
    ("lucas", "Lucas Ribeiro", "Pai", "lucas@teajudo.app", "family", None, None, False),
    ("elisa", "Elisa Costa", "Mãe", "elisa@teajudo.app", "family", None, None, False),
    ("theo", "Theo Lima", "Tutor", "theo@teajudo.app", "family", None, None, False),
]

POSTS = [
    (
        "laura",
        "Autismo e Educação",
        "Crianças autistas aprendem melhor com rotina previsível, apoio visual e tempo para processar cada etapa. Na escola, combinar com o professor sinais simples para pausas ajuda a reduzir crises e aumenta a participação nas atividades.",
    ),
    (
        "helena",
        "Sensibilidade Sensorial no Autismo",
        "Muitas crianças no espectro sentem sons, luzes e texturas com mais intensidade. Observe o que antecede o desconforto e prepare o ambiente: fones abafadores, luz indireta e roupas sem etiqueta fazem diferença no dia a dia.",
    ),
    (
        "gabriel",
        "Como lidar com as crises",
        "Durante uma crise, menos é mais: fale pouco, reduza estímulos e garanta a segurança. Depois, com calma, tente entender o gatilho. Registrar os episódios ajuda a família e a equipe.",
    ),
    (
        "giovanni",
        "Diagnóstico: por onde começar",
        "Ao notar sinais como pouco contato visual ou atraso na fala, procure o pediatra. A avaliação é feita por uma equipe e a intervenção pode começar antes mesmo do laudo fechado.",
    ),
    (
        "laura",
        "Rotina visual em casa",
        "Cartões com imagens de cada atividade mostram à criança o que vem depois. Comece com poucos passos, como acordar, tomar café e escovar os dentes, e aumente aos poucos.",
    ),
    (
        "gabriel",
        "Cuidar de quem cuida",
        "Pais e cuidadores também precisam de apoio. Dividir tarefas, descansar e conversar com outras famílias reduz o estresse e melhora o convívio.",
    ),
]

PRODUCTS = [
    (
        "helena",
        "Alimentação e Suplementação",
        "Guia sobre seletividade alimentar no TEA e quando considerar suplementação, sempre com acompanhamento.",
        3000,
    ),
    (
        "helena",
        "Webinar: Sono para o autista, a importância",
        "O sono de qualidade é essencial para o desenvolvimento e o bem-estar da pessoa com autismo. Neste webinar, rotinas e estratégias práticas para a família.",
        1500,
    ),
    ("laura", "Rotina visual para imprimir", "Cartões de rotina para casa e escola.", 1200),
]

GROUP_MESSAGES = {
    "Pais Atípicos - PB": [
        ("julia", "Meu filho está passando pelo processo de diagnóstico. Por onde vocês começaram?"),
        ("lucas", "A escola do meu filho tinha uma sala de recursos, ajudou muito no começo."),
        (
            "helena",
            "Bom, vocês estariam dispostos a agendar uma consulta comigo? Uma videoconferência já ajuda bastante.",
        ),
        ("julia", "Obrigada! Vou falar com você no privado."),
    ],
    "Pais de Campina Grande": [
        ("lucas", "Alguém conhece terapeuta ocupacional que atenda pelo plano?"),
        ("elisa", "Na Rede de Apoio tem clínicas e ONGs daqui da cidade."),
    ],
    "Unidos pelo Amor": [("theo", "Encontro do grupo no sábado, às 15h, na praça!")],
}

DIRECT_MESSAGES = {
    "helena": ["Olá! Boa tarde!", "Tudo certo para nossa reunião hoje?", "Lembrando que será às 16h."],
    "laura": ["Oi! O acompanhamento escolar começa na segunda."],
    "giovanni": ["Os exames chegaram, podemos conversar amanhã."],
}


def seed(conn) -> None:
    if config.PRODUCTION:
        sys.exit("Recusado: APP_ENV=production. Dados de demonstração só em desenvolvimento.")
    if conn.execute("SELECT 1 FROM users WHERE email = 'demo@teajudo.app'").fetchone():
        print("Dados de demonstração já existem.")
        return

    def insert(sql, *params):
        return conn.execute(sql + " RETURNING *", params).fetchone()

    password, ids = hash_password("teajudo123"), {}
    for key, name, occupation, email, role, specialty, council, verified in USERS:
        ids[key] = insert(
            "INSERT INTO users (name, occupation, email, password_hash, role, consent_version) VALUES (%s, %s, %s, %s, %s, %s)",
            name,
            occupation,
            email,
            password,
            role,
            config.CONSENT_VERSION,
        )["id"]
        if specialty:
            conn.execute(
                "INSERT INTO professionals (user_id, specialty, council, registry, verified_at)"
                " VALUES (%s, %s, %s, 'DEMO', CASE WHEN %s THEN now() END)",
                [ids[key], specialty, council, verified],
            )
    posts = [
        insert("INSERT INTO posts (author_id, title, body) VALUES (%s, %s, %s)", ids[a], t, b)["id"]
        for a, t, b in POSTS
    ]
    conn.execute(
        "INSERT INTO comments (post_id, author_id, text) VALUES (%s, %s, %s)",
        [posts[2], ids["julia"], "Registrar os episódios mudou nossa rotina aqui em casa."],
    )
    for who, title, description, cents in PRODUCTS:
        conn.execute(
            "INSERT INTO products (professional_id, title, description, price_cents) VALUES (%s, %s, %s, %s)",
            [ids[who], title, description, cents],
        )

    def say(chat, who, text):
        conn.execute(
            "INSERT INTO messages (chat_id, sender_id, client_id, text) VALUES (%s, %s, %s, %s)",
            [chat, ids[who], uuid4(), text],
        )

    def join(chat, who):
        conn.execute(
            "INSERT INTO chat_members (chat_id, user_id) VALUES (%s, %s) ON CONFLICT DO NOTHING", [chat, ids[who]]
        )

    for name, messages in GROUP_MESSAGES.items():
        chat = conn.execute("SELECT id FROM chats WHERE kind = 'group' AND name = %s", [name]).fetchone()["id"]
        join(chat, "matheus")
        for who, text in messages:
            join(chat, who)
            say(chat, who, text)
    for who, messages in DIRECT_MESSAGES.items():
        low, high = sorted([ids["matheus"], ids[who]])
        chat = insert("INSERT INTO chats (kind, user_low, user_high) VALUES ('direct', %s, %s)", low, high)["id"]
        join(chat, "matheus")
        join(chat, who)
        for text in messages:
            say(chat, who, text)
    print("Dados de demonstração criados. Entre com demo@teajudo.app / teajudo123.")
