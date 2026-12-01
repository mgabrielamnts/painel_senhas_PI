# Arquitetura do projeto — Vida+ Saúde / Painel de Senhas

Documento de apoio para a apresentação em vídeo (o `README.md` contém apenas os nomes do grupo, conforme o enunciado).

## Visão geral

Sistema de gestão de filas: o paciente retira a senha (totem), acompanha pelo celular, o atendente chama a próxima, o painel exibe a chamada e a gestão consulta estatísticas.

## MVC

| Camada | Onde está | Papel |
|---|---|---|
| Model | `model/` (`Senha`, `TipoSenha`, `StatusSenha`) | Dados e regras da própria senha |
| View | `resources/templates/` (Thymeleaf) + `static/` (CSS/JS) | Telas: atendimento, painel, totem, acompanhar, estatísticas |
| Controller | `controller/` | Recebe a rota da tela, monta o modelo e devolve a view |
| Service | `service/GerenciadorSenhasService` | Regra de negócio e fila (camada entre controller e model) |
| API REST | `api/` | Endpoints JSON usados pelas telas (e por qualquer app futuro) |

## Singleton

`GerenciadorSenhasService.getInstancia()` — instância única que guarda as filas, o histórico e o registro de atendimentos. Todos os controllers (view e API) compartilham o mesmo estado.

## Factory Method

`factory/`: `SenhaFactory` (contrato), `SenhaNormalFactory` e `SenhaPreferencialFactory` (criadores concretos) e `SenhaFactoryProvider` (escolhe a fábrica pelo `TipoSenha`). O Singleton só controla a numeração e delega a criação da `Senha` à fábrica. Novo tipo de senha = nova classe + um registro no provider.

## API REST (Back-End)

| Método | Rota | Função |
|---|---|---|
| POST | `/api/senhas?tipo=NORMAL\|PREFERENCIAL` | Gera senha (totem) |
| GET | `/api/senhas/{numero}` | Status e posição na fila (404 se não existe) |
| POST | `/api/atendimento/chamar?guiche=1&tipo=NORMAL` | Chama a próxima da fila |
| GET | `/api/painel` | Estado do painel público |
| GET | `/api/estatisticas` | Métricas de atendimento |

## Estatística Aplicada

`estatistica/EstatisticaService` calcula, a partir dos horários de geração e chamada de cada senha: total atendido, **média de senhas por guichê**, **tempo médio de espera**, **desvio padrão** do tempo de espera e tempo médio por tipo. Tela: `/estatisticas`.

## Mobile

Interface responsiva (touch-first), servida pelo próprio sistema:

- `/totem` — tablet na recepção: o paciente toca no tipo de senha e recebe o número e a posição na fila.
- `/acompanhar?numero=N001` — celular do paciente: posição, status e tempo decorrido, atualizados a cada 4 s pela API.

## Páginas

`/` · `/atendimento` · `/painel` · `/totem` · `/acompanhar` · `/estatisticas`
