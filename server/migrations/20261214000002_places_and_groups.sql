-- migrate:up
-- Instituições reais; endereços de fontes públicas, consultadas em 14/12/2026. Confirmar antes de divulgar.
-- shortcut: coordenadas no nível da rua (OpenStreetMap); o app busca rotas pelo endereço escrito.
INSERT INTO places (name, type, description, address, phone, lat, lng) VALUES
    ('Casa da Lili', 'ngo', 'Associação de assistência psicossocial gratuita a crianças atípicas e suas famílias.', 'Rua José de Alencar, 807, Prata', NULL, -7.2223, -35.8957),
    ('ACPA', 'ngo', 'Associação Campinense de Pais de Autistas.', 'Rua Pedro Otávio de Farias Leite, 503, Jardim Paulistano', NULL, -7.2452, -35.8944),
    ('Instituto Viver Autismo', 'ngo', 'Instituto voltado ao autismo em Campina Grande.', 'Rua Severino Galileu, 908, Jardim Paulistano', NULL, -7.2447, -35.8963),
    ('APAE Campina Grande', 'ngo', 'Associação de Pais e Amigos dos Excepcionais.', 'Rua Professora Eutécia Vital Ribeiro, 525, Catolé', '(83) 3315-8700', -7.2380, -35.8736),
    ('UNINASSAU - Clínica-escola', 'clinic', 'Clínica-escola de Psicologia, no campus Estação Velha.', 'Rua Antônio Carvalho de Souza, 295, Estação Velha', NULL, -7.2311, -35.8883),
    ('Centro de Atendimento ao Autista', 'clinic', 'Serviço estadual para pessoas com TEA. Confirme a forma de acesso antes de ir.', 'Rua Salvino Oliveira Neto, 627, Jardim Tavares', NULL, -7.2122, -35.8732),
    ('Clínica Escola do Autismo (AFETO)', 'school', 'Clínica-escola municipal, com atendimento pelo SUS.', 'Rua Antônio Campos, 252, Lauritzen', NULL, -7.2130, -35.8793);

INSERT INTO chats (kind, name) VALUES
    ('group', 'Pais Atípicos - PB'),
    ('group', 'Pais de Campina Grande'),
    ('group', 'Unidos pelo Amor');

-- migrate:down
-- Só para frente: corrija com uma nova migração.
