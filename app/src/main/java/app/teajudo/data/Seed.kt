package app.teajudo.data

/** Conteúdo de demonstração. Pessoas, instituições e telefones são fictícios. */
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
                Message("Elisa Costa", "A Clínica Espaço Ser atende, está na Rede de Apoio.", "09:40", false),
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

    // Coordenadas em Campina Grande-PB, usadas só para abrir o app de mapas em "Rotas".
    val places = listOf(
        Place(1, "Instituto Abraço Azul", PlaceType.ONG, 1.0, 5, "ONG que oferece grupos de apoio para famílias, oficinas e orientação jurídica sobre direitos da pessoa com TEA.", "(83) 90000-0001", -7.2210, -35.8800, 0.30f, 0.30f),
        Place(2, "Casa Girassol", PlaceType.ONG, 3.9, 4, "Espaço de convivência com atividades de arte e música adaptadas.", "(83) 90000-0002", -7.2400, -35.8950, 0.15f, 0.85f),
        Place(3, "Clínica Espaço Ser", PlaceType.CLINICA, 2.8, 5, "Tratamento multidisciplinar integrado, sob supervisão de especialista em Análise do Comportamento Aplicada (ABA). Fonoaudiologia, terapia ocupacional e psicologia.", "(83) 90000-0003", -7.2300, -35.8700, 0.25f, 0.65f),
        Place(4, "Centro de Terapias Integradas", PlaceType.CLINICA, 8.1, 4, "Atendimento pediátrico e neurológico, com avaliação diagnóstica.", "(83) 90000-0004", -7.2600, -35.9100, 0.55f, 0.15f),
        Place(5, "Escola Caminhos", PlaceType.ESCOLA, 3.4, 5, "Escola com sala de recursos multifuncionais e profissional de apoio.", "(83) 90000-0005", -7.2250, -35.8650, 0.85f, 0.80f),
        Place(6, "Escola Arco-Íris", PlaceType.ESCOLA, 5.3, 4, "Educação infantil inclusiva, turmas reduzidas.", "(83) 90000-0006", -7.2150, -35.9000, 0.75f, 0.40f),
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
