package app.teajudo.data

/** Conteúdo de demonstração. Pessoas e conversas são fictícias; os locais de apoio são reais. */
object Seed {
    val users = listOf(
        User("Matheus Andrade", "Pai", "demo@teajudo.app", "teajudo123", Role.FAMILIA),
        User("Helena Prado", "Médica pediatra", "helena@teajudo.app", "teajudo123", Role.PROFISSIONAL),
    )

    val posts = listOf(
        Post(
            1, "Laura Mendes", "Pedagoga", "Autismo e Educação",
            "Crianças autistas aprendem melhor com rotina previsível, apoio visual e tempo para processar " +
                "cada etapa. Na escola, combinar com o professor sinais simples para pausas ajuda a reduzir " +
                "crises e aumenta a participação nas atividades.",
            likes = 86,
        ),
        Post(
            2, "Helena Prado", "Médica pediatra", "Sensibilidade Sensorial no Autismo",
            "Muitas crianças no espectro sentem sons, luzes e texturas com mais intensidade. Observe o que " +
                "antecede o desconforto e prepare o ambiente: fones abafadores, luz indireta e roupas sem " +
                "etiqueta fazem diferença no dia a dia.",
            likes = 124,
        ),
        Post(
            3, "Gabriel Souza", "Psicólogo", "Como lidar com as crises",
            "Durante uma crise, menos é mais: fale pouco, reduza estímulos e garanta a segurança. Depois, " +
                "com calma, tente entender o gatilho. Registrar os episódios ajuda a família e a equipe.",
            likes = 57,
            comments = listOf(Comment("Júlia Santos", "Registrar os episódios mudou nossa rotina aqui em casa.")),
        ),
        Post(
            4, "Giovanni Rocha", "Neuropediatra", "Diagnóstico: por onde começar",
            "Ao notar sinais como pouco contato visual ou atraso na fala, procure o pediatra. A avaliação é " +
                "feita por uma equipe e a intervenção pode começar antes mesmo do laudo fechado.",
            likes = 98,
        ),
        Post(
            5, "Laura Mendes", "Pedagoga", "Rotina visual em casa",
            "Cartões com imagens de cada atividade mostram à criança o que vem depois. Comece com poucos " +
                "passos, como acordar, tomar café e escovar os dentes, e aumente aos poucos.",
            likes = 73,
        ),
        Post(
            6, "Gabriel Souza", "Psicólogo", "Cuidar de quem cuida",
            "Pais e cuidadores também precisam de apoio. Dividir tarefas, descansar e conversar com outras " +
                "famílias reduz o estresse e melhora o convívio.",
            likes = 141,
        ),
    )

    val chats = listOf(
        Chat(
            1, "Pais Atípicos - PB", especifico = false, unread = 2, messages = listOf(
                Message("Júlia Santos", "Meu filho está passando pelo processo de diagnóstico. Por onde vocês começaram?", "13:02", false),
                Message("Lucas Ribeiro", "A escola do meu filho tinha uma sala de recursos, ajudou muito no começo.", "13:10", false),
                Message("Dra. Helena Prado", "Bom, vocês estariam dispostos a agendar uma consulta comigo? Uma videoconferência já ajuda bastante.", "13:25", false),
                Message("Júlia Santos", "Obrigada! Vou falar com você no privado.", "13:31", false),
            ),
        ),
        Chat(
            2, "Pais de Campina Grande", especifico = false, messages = listOf(
                Message("Lucas Ribeiro", "Alguém conhece terapeuta ocupacional que atenda pelo plano?", "09:14", false),
                Message("Elisa Costa", "Na Rede de Apoio tem clínicas e ONGs daqui da cidade.", "09:40", false),
            ),
        ),
        Chat(
            3, "Unidos pelo Amor", especifico = false, messages = listOf(
                Message("Theo Lima", "Encontro do grupo no sábado, às 15h, na praça!", "18:03", false),
            ),
        ),
        Chat(
            4, "Dra. Helena Prado", especifico = true, professionalId = 1, unread = 1, messages = listOf(
                Message("Dra. Helena Prado", "Olá! Boa tarde!", "14:01", false),
                Message("Dra. Helena Prado", "Tudo certo para nossa reunião hoje?", "14:02", false),
                Message("Dra. Helena Prado", "Lembrando que será às 16h.", "14:02", false),
            ),
        ),
        Chat(
            5, "Pedagoga Laura Mendes", especifico = true, professionalId = 2, messages = listOf(
                Message("Laura Mendes", "Oi! O acompanhamento escolar começa na segunda.", "10:20", false),
            ),
        ),
        Chat(
            6, "Dr. Giovanni Rocha", especifico = true, professionalId = 3, messages = listOf(
                Message("Dr. Giovanni Rocha", "Os exames chegaram, podemos conversar amanhã.", "16:45", false),
            ),
        ),
        Chat(
            7, "Psicólogo Gabriel Souza", especifico = true, professionalId = 4, messages = listOf(
                Message("Gabriel Souza", "Como foi a semana com a nova rotina?", "08:30", false),
            ),
        ),
    )

    // Instituições reais; endereços de fontes públicas, consultadas em 14/12/2026. Confirmar antes de divulgar.
    // shortcut: coordenadas no nível da rua (OpenStreetMap); "Rotas" busca pelo endereço escrito.
    val places = listOf(
        Place(1, "Casa da Lili", PlaceType.ONG, "Associação de assistência psicossocial gratuita a crianças atípicas e suas famílias.", "Rua José de Alencar, 807, Prata", null, -7.2223, -35.8957),
        Place(2, "ACPA", PlaceType.ONG, "Associação Campinense de Pais de Autistas.", "Rua Pedro Otávio de Farias Leite, 503, Jardim Paulistano", null, -7.2452, -35.8944),
        Place(3, "Instituto Viver Autismo", PlaceType.ONG, "Instituto voltado ao autismo em Campina Grande.", "Rua Severino Galileu, 908, Jardim Paulistano", null, -7.2447, -35.8963),
        Place(4, "APAE Campina Grande", PlaceType.ONG, "Associação de Pais e Amigos dos Excepcionais.", "Rua Professora Eutécia Vital Ribeiro, 525, Catolé", "(83) 3315-8700", -7.2380, -35.8736),
        Place(5, "UNINASSAU - Clínica-escola", PlaceType.CLINICA, "Clínica-escola de Psicologia, no campus Estação Velha.", "Rua Antônio Carvalho de Souza, 295, Estação Velha", null, -7.2311, -35.8883),
        Place(6, "Centro de Atendimento ao Autista", PlaceType.CLINICA, "Serviço estadual para pessoas com TEA. Confirme a forma de acesso antes de ir.", "Rua Salvino Oliveira Neto, 627, Jardim Tavares", null, -7.2122, -35.8732),
        Place(7, "Clínica Escola do Autismo (AFETO)", PlaceType.ESCOLA, "Clínica-escola municipal, com atendimento pelo SUS.", "Rua Antônio Campos, 252, Lauritzen", null, -7.2130, -35.8793),
    )

    val professionals = listOf(
        Professional(
            1, "Helena Prado", "Médica Pediatra", 5, verified = true, products = listOf(
                Product(1, "Alimentação e Suplementação", "Guia sobre seletividade alimentar no TEA e quando considerar suplementação, sempre com acompanhamento.", 30.0),
                Product(2, "Webinar: Sono para o autista, a importância", "O sono de qualidade é essencial para o desenvolvimento e o bem-estar da pessoa com autismo. Neste webinar, rotinas e estratégias práticas para a família.", 15.0),
            ),
        ),
        Professional(2, "Laura Mendes", "Pedagoga", 5, verified = true, products = listOf(
            Product(3, "Rotina visual para imprimir", "Cartões de rotina para casa e escola.", 12.0),
        )),
        Professional(3, "Giovanni Rocha", "Neuropediatra", 4, verified = true, products = emptyList()),
        Professional(4, "Gabriel Souza", "Psicólogo", 5, verified = false, products = emptyList()),
    )
}
