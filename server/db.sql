-- Dados de demonstração, os mesmos do app (Seed.kt). Roda só na criação do volume.
-- Pessoas são fictícias; os locais são instituições reais, com dados públicos a confirmar.
CREATE EXTENSION IF NOT EXISTS unaccent;

CREATE TABLE posts (id int PRIMARY KEY, autor text NOT NULL, funcao text NOT NULL, titulo text NOT NULL, texto text NOT NULL);
CREATE TABLE comentarios (id serial PRIMARY KEY, post_id int NOT NULL REFERENCES posts, autor text NOT NULL, texto text NOT NULL);
CREATE TABLE locais (
  id int PRIMARY KEY, nome text NOT NULL, tipo text NOT NULL CHECK (tipo IN ('ONG', 'CLINICA', 'ESCOLA')),
  descricao text NOT NULL, endereco text NOT NULL, telefone text, lat double precision NOT NULL, lng double precision NOT NULL
);

INSERT INTO posts VALUES
  (1, 'Laura Mendes', 'Pedagoga', 'Autismo e Educação', 'Crianças autistas aprendem melhor com rotina previsível, apoio visual e tempo para processar cada etapa. Na escola, combinar com o professor sinais simples para pausas ajuda a reduzir crises e aumenta a participação nas atividades.'),
  (2, 'Helena Prado', 'Médica pediatra', 'Sensibilidade Sensorial no Autismo', 'Muitas crianças no espectro sentem sons, luzes e texturas com mais intensidade. Observe o que antecede o desconforto e prepare o ambiente: fones abafadores, luz indireta e roupas sem etiqueta fazem diferença no dia a dia.'),
  (3, 'Gabriel Souza', 'Psicólogo', 'Como lidar com as crises', 'Durante uma crise, menos é mais: fale pouco, reduza estímulos e garanta a segurança. Depois, com calma, tente entender o gatilho. Registrar os episódios ajuda a família e a equipe.'),
  (4, 'Giovanni Rocha', 'Neuropediatra', 'Diagnóstico: por onde começar', 'Ao notar sinais como pouco contato visual ou atraso na fala, procure o pediatra. A avaliação é feita por uma equipe e a intervenção pode começar antes mesmo do laudo fechado.'),
  (5, 'Laura Mendes', 'Pedagoga', 'Rotina visual em casa', 'Cartões com imagens de cada atividade mostram à criança o que vem depois. Comece com poucos passos, como acordar, tomar café e escovar os dentes, e aumente aos poucos.'),
  (6, 'Gabriel Souza', 'Psicólogo', 'Cuidar de quem cuida', 'Pais e cuidadores também precisam de apoio. Dividir tarefas, descansar e conversar com outras famílias reduz o estresse e melhora o convívio.');

INSERT INTO comentarios (post_id, autor, texto) VALUES
  (3, 'Júlia Santos', 'Registrar os episódios mudou nossa rotina aqui em casa.');

INSERT INTO locais VALUES
  (1, 'Casa da Lili', 'ONG', 'Associação de assistência psicossocial gratuita a crianças atípicas e suas famílias.', 'Rua José de Alencar, 807, Prata', NULL, -7.2223, -35.8957),
  (2, 'ACPA', 'ONG', 'Associação Campinense de Pais de Autistas.', 'Rua Pedro Otávio de Farias Leite, 503, Jardim Paulistano', NULL, -7.2452, -35.8944),
  (3, 'Instituto Viver Autismo', 'ONG', 'Instituto voltado ao autismo em Campina Grande.', 'Rua Severino Galileu, 908, Jardim Paulistano', NULL, -7.2447, -35.8963),
  (4, 'APAE Campina Grande', 'ONG', 'Associação de Pais e Amigos dos Excepcionais.', 'Rua Professora Eutécia Vital Ribeiro, 525, Catolé', '(83) 3315-8700', -7.2380, -35.8736),
  (5, 'UNINASSAU - Clínica-escola', 'CLINICA', 'Clínica-escola de Psicologia, no campus Estação Velha.', 'Rua Antônio Carvalho de Souza, 295, Estação Velha', NULL, -7.2311, -35.8883),
  (6, 'Centro de Atendimento ao Autista', 'CLINICA', 'Serviço estadual para pessoas com TEA. Confirme a forma de acesso antes de ir.', 'Rua Salvino Oliveira Neto, 627, Jardim Tavares', NULL, -7.2122, -35.8732),
  (7, 'Clínica Escola do Autismo (AFETO)', 'ESCOLA', 'Clínica-escola municipal, com atendimento pelo SUS.', 'Rua Antônio Campos, 252, Lauritzen', NULL, -7.2130, -35.8793);
