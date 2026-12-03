# Vida+ Saúde — Painel de Senhas

Projeto Integrador desenvolvido no 4º ciclo do curso de Análise e Desenvolvimento de Sistemas da FATEC Franca, como parte da Atividade Curricular de Extensão (ACE).

O projeto tem como objetivo organizar o fluxo de atendimento em unidades públicas de saúde, proporcionando maior transparência aos pacientes e disponibilizando informações para auxiliar a gestão.

## Funcionalidades

- Emissão de senhas normais e preferenciais.
- Totem de autoatendimento.
- Gerenciamento de filas e atendimento por guichê.
- Painel de chamadas com atualização automática.
- Finalização automática e manual dos atendimentos.
- Aplicativo mobile para emissão e acompanhamento de senhas.
- Histórico individual de senhas no aplicativo.
- Indicadores estatísticos de atendimento.
- Persistência dos dados após reinicialização do sistema.

## Tecnologias utilizadas

- Java 17
- Spring Boot
- Maven
- Thymeleaf
- HTML, CSS e JavaScript
- React Native e Expo
- AsyncStorage
- H2 e JDBC
- API REST e JSON

## Arquitetura e padrões de projeto

- **MVC:** separação das responsabilidades entre modelos, interfaces e controladores.
- **Singleton:** centralização do gerenciamento das filas e dos atendimentos.
- **Factory Method:** criação de senhas conforme o tipo de atendimento.

## Como executar o projeto

### Pré-requisitos

- Java 17
- Maven
- Node.js 24 e npm
- Git
- Expo Go instalado no celular

### 1. Clonar o repositório

```bash
git clone https://github.com/mgabrielamnts/painel_senhas_PI.git
cd painel_senhas_PI
git checkout feat/adequacao-pi
```

### 2. Executar o backend

```bash
cd gerador
mvn spring-boot:run
```

O banco de dados H2 será criado automaticamente na primeira execução.

### 3. Acessar o sistema

| Interface | Endereço |
|---|---|
| Página inicial | http://localhost:8080 |
| Totem | http://localhost:8080/totem |
| Atendimento | http://localhost:8080/atendimento |
| Painel de chamadas | http://localhost:8080/painel |
| Estatísticas | http://localhost:8080/estatisticas |
| Acompanhamento | http://localhost:8080/acompanhar |

### 4. Executar o aplicativo mobile

Com o backend em execução, abra outro terminal na raiz do projeto:

```bash
cd mobile
npm install
npx expo start --lan
```

Escaneie o QR Code utilizando o Expo Go.

O computador e o celular devem estar conectados à mesma rede Wi-Fi. Caso a conexão automática não funcione, informe o endereço IP do computador nas configurações do aplicativo.

## Integrantes

- João Pedro Pierroni da Silva
- Ana Gabriela da Silva Ferreira
- Rillary Gabrielly da Silva
- Anna Clara de Almeida
- Maria Gabriela Martins de Souza
- Rick Sander G. Nascimento

**Instituição:** FATEC Franca — Centro Paula Souza

**Curso:** Análise e Desenvolvimento de Sistemas

**Ano:** 2026
