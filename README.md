# EventIF

Sistema de gestão de eventos acadêmicos para a disciplina Tópicos em Java para a Web do IFCE. O visitante consulta a programação, o participante reserva vagas, o organizador registra presença e a aplicação emite um certificado com a carga horária efetivamente cumprida.

- **Integrante 1** — [preencher nome]
- **Integrante 2** — [preencher nome ou indicar trabalho individual]
- **Vídeo da equipe** — [preencher link de acesso após a gravação]. O [roteiro de demonstração](docs/roteiro-video.md) reserva menos de dez minutos para a apresentação.

## Início rápido com Docker

Use Git e Docker Engine com o plugin Compose v2 ou Docker Desktop em modo de contêineres Linux. É necessário acesso à internet no primeiro build para baixar as imagens e as dependências do Maven. O próprio contêiner compila o projeto e executa os testes.

```sh
git clone https://github.com/ronalucas-dotcom/Trabalho_TJW_EventIF.git
cd Trabalho_TJW_EventIF
docker compose config --quiet
docker compose up --build
```

Se já tiver o projeto no computador, execute os dois últimos comandos na pasta que contém o `pom.xml`. Aguarde a inicialização do Tomcat e abra a [agenda pública](http://localhost:8080). O Compose aguarda o healthcheck do PostgreSQL 18 antes de iniciar a aplicação. A porta publicada aceita conexões da própria máquina.

Em outro terminal, consulte `docker compose ps` e `docker compose logs app`. Use `docker compose down` para encerrar os serviços. O volume nomeado `postgres_data` preserva usuários, presenças e inscrições entre execuções.

## Executar com Maven e PostgreSQL local

Use um JDK **21**, PostgreSQL **18** com servidor em execução e o cliente `psql`. O Maven Wrapper baixa o Maven **3.9.15** no primeiro uso. Confira `java -version` e configure `JAVA_HOME` para o diretório do JDK 21 caso tenha várias versões. O perfil padrão `dev` conecta ao banco `eventif` em `localhost:5432`.

1. Entre como administrador do seu PostgreSQL com `psql -h localhost -U postgres -d postgres`. No Windows também é possível usar o SQL Shell instalado com o banco.
2. Em uma instalação nova, execute os comandos SQL abaixo. O banco pertence ao usuário da aplicação. A senha abaixo serve exclusivamente para avaliação local.

   ```sql
   CREATE ROLE eventif LOGIN PASSWORD 'EventIF-local-banco-2026';
   CREATE DATABASE eventif OWNER eventif;
   ```

3. Na raiz do projeto, inicie a aplicação. No PowerShell, execute `.\mvnw.cmd spring-boot:run`. No Linux ou macOS, use os comandos abaixo.

   ```sh
   chmod +x mvnw
   ./mvnw spring-boot:run
   ```

4. Abra [localhost:8080](http://localhost:8080). Para encerrar, pressione Ctrl+C no terminal do servidor. Para executar o pacote compilado, use `java -jar target/eventif-1.0.0.jar` com o mesmo banco e as mesmas variáveis.

O Hibernate cria ou atualiza as tabelas do projeto. Use um banco dedicado. Em uma instalação já existente, configure as credenciais desse banco no ambiente do processo. Por exemplo, no PowerShell:

```powershell
$env:DB_URL = 'jdbc:postgresql://127.0.0.1:5432/eventif'
$env:DB_USER = 'eventif'
$env:DB_PASSWORD = 'EventIF-local-banco-2026'
.\mvnw.cmd spring-boot:run
```

## Contas de demonstração

| Perfil inicial | E-mail | Senha de desenvolvimento |
|---|---|---|
| Participante | `participante@eventif.test` | `Demo-Participante-2026!` |
| Organizadora da Semana da Computação | `organizador@eventif.test` | `Demo-Organizador-2026!` |
| Organizador da Jornada de Extensão | `organizador2@eventif.test` | `Demo-Organizador-2026!` |
| Administrador | `admin@eventif.test` | `Demo-Admin-2026!` |

Na primeira carga de demonstração, os dois eventos são publicados com atividades futuras. Os dias são calculados a partir da data dessa primeira execução. A carga e seu marcador são gravados na mesma transação. Reiniciar mantém datas, edições, inscrições e perfis. A segunda conta organizadora permite verificar a proteção por proprietário.

## Configuração

O Compose tem valores locais para a avaliação. Para personalizá-los, copie `.env.example` para `.env` e ajuste antes da primeira subida. O Compose lê esse arquivo. Na execução via Maven, exporte as variáveis no shell ou defina-as na configuração de execução da IDE.

| Variável | Uso |
|---|---|
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Banco, usuário e senha criados na primeira inicialização do volume Docker. |
| `APP_PORT` | Porta publicada pelo Compose. Padrão 8080. Na execução Java, use `SERVER_PORT`. |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexão JDBC na execução local. O Compose define os três valores para o serviço `db`. |
| `SPRING_PROFILES_ACTIVE` | `dev` para desenvolvimento, `docker` no contêiner e `test` na suíte. O driver H2 tem escopo Maven de teste. |
| `EVENTIF_DEMO` | `true` carrega os exemplos uma vez. Com `false`, a inicialização ainda garante os perfis e provisiona a conta administrativa. |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Conta administrativa inicial. |
| `ORGANIZADOR_PASSWORD`, `PARTICIPANTE_PASSWORD` | Senhas iniciais das contas de demonstração. |

As senhas de inicialização exigem pelo menos 12 caracteres e no máximo 72 bytes. Alterar essas variáveis não redefine a senha de contas existentes. Para uso fora da demonstração, forneça senhas próprias, desative a carga de exemplos antes da primeira inicialização, use HTTPS e habilite o cookie seguro com `SERVER_SERVLET_SESSION_COOKIE_SECURE=true`.

## Funcionalidades e permissões

| Quem acessa | O que pode fazer |
|---|---|
| Visitante | Filtrar a agenda por categoria, navegar pelas páginas de seis eventos publicados, consultar atividades e vagas, criar conta e iniciar sessão. |
| Participante | Inscrever-se em atividades, cancelar as próprias inscrições antes do início, acompanhar presenças e imprimir certificados. |
| Organizador | Criar eventos em rascunho, editar, publicar e encerrar eventos próprios, administrar atividades, consultar inscritos e salvar presenças por checkbox. |
| Administrador | Criar, editar e excluir categorias disponíveis, listar usuários e conceder ou retirar o perfil de organizador. |

O cadastro público atribui o perfil de participante. Os perfis são cumulativos. Uma alteração de perfil expira as sessões ativas da pessoa afetada após a confirmação da transação. No próximo login, o menu passa a refletir as novas permissões.

**Fluxo para avaliar o certificado.** Entre como participante, escolha uma atividade da Semana da Computação e confirme a inscrição. Entre como `organizador@eventif.test`, abra **Meus eventos → Gerenciar atividades → Inscritos e presença**, marque a pessoa e salve. Encerre o evento somente depois de conferir a lista. Volte à conta do participante e abra **Minhas inscrições → Ver certificado do evento → Imprimir certificado**. A impressão contém o nome, o evento e a soma das horas das atividades com presença.

## Arquitetura e persistência

Java 21, Spring Boot 3.5.14, Spring MVC, Thymeleaf com Extras Spring Security, Bootstrap 5.3.3 servido pela aplicação, Spring Data JPA/Hibernate, Spring Security 6, Bean Validation e PostgreSQL. Os testes usam JUnit 5, Mockito, Spring Boot Test, MockMvc e H2.

O pacote-base é `br.edu.ifce.eventif`, em `src/main/java`.

| Diretório | Responsabilidade |
|---|---|
| `config` e `security` | Inicialização, relógio de Fortaleza, filtro HTTP, login por e-mail, BCrypt e atualização das sessões. |
| `controller` | Requisições MVC, respostas HTTP, modelos das views, validação dos formulários e mensagens após redirecionamento. |
| `form`, `dto` | Campos editáveis e projeções de consulta. O organizador e o participante vêm da sessão autenticada. |
| `service` | Transações, verificação do proprietário, datas, vagas, presença, conflitos de agenda e certificação. |
| `repository` e `model` | Consultas, bloqueios, mapeamentos JPA e restrições do banco. |
| `exception` | Erros de regra de negócio e de recurso ausente que a camada MVC apresenta em português. |
| `src/main/resources/templates` e `static` | Views, fragments, Bootstrap via WebJar, estilos locais, impressão e confirmação das ações. |
| `src/test` | Testes de domínio, repositórios e fluxos HTTP com o perfil de testes. |

Um **Usuario** possui vários **Perfil**, e um mesmo perfil pertence a vários usuários. Cada **Evento** pertence a uma **Categoria** e a um organizador. Cada **Atividade** pertence a um evento. Cada **Inscricao** liga um participante a uma atividade com data, hora e presença. O banco exige um par usuário/atividade único. O certificado é calculado sob demanda.

O catálogo filtra pelo status no banco e calcula as vagas com uma agregação. A inscrição bloqueia o evento, a atividade e o participante dentro de uma transação. Assim, a inscrição disputa a última vaga sob o mesmo bloqueio e também verifica conflitos entre eventos simultâneos. Atividades consecutivas, em que uma termina exatamente quando a outra começa, são permitidas.

As inscrições fecham no início da atividade. A exclusão preserva registros com inscritos. O encerramento consolida as presenças, inclusive se o organizador encerrar o evento antes da data prevista. O certificado soma somente a carga horária confirmada. O formulário de logout e as operações de escrita usam POST com CSRF. Um organizador que troca o ID por um evento de outro proprietário recebe HTTP 403.

## Testes e pacote executável

No Linux ou macOS, execute na raiz:

```sh
./mvnw test
./mvnw clean package
```

No PowerShell:

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean package
```

O build limpo também executa os testes e gera `target/eventif-1.0.0.jar`. Os relatórios por classe ficam em `target/surefire-reports`. A suíte cria seus próprios dados em H2, inclusive nas disputas entre transações independentes. O banco PostgreSQL de desenvolvimento pode permanecer desligado durante os testes.

Na verificação da entrega, os 40 testes passaram em Java 21. O JAR também iniciou sobre PostgreSQL 18.4. Foram exercitados os formulários dos três perfis, as negativas de acesso, o filtro, a paginação, a promoção da fila e o download de um certificado de uma página. O cliente Compose validou a configuração. A execução dos contêineres ainda precisa ser confirmada em uma máquina com daemon Docker ativo.

## Extras e limites

O sistema detecta inscrições com sobreposição de horários, inclusive entre eventos diferentes. A suíte cobre as regras RN01–RN07, acesso por perfil, propriedade, concorrência e o fluxo até o certificado.

Em uma atividade lotada, o participante pode escolher **Entrar na lista de espera** e acompanhar ou retirar o pedido em **Minhas inscrições**. O cancelamento de uma inscrição ou o aumento de capacidade promove os pedidos por ordem de entrada na mesma transação. O serviço revalida o perfil e o horário antes de confirmar cada vaga. Se a pessoa tiver assumido um compromisso conflitante, o pedido perde a vez e a vaga passa ao próximo da fila.

Na página do certificado, **Baixar PDF** gera o arquivo no servidor com as mesmas verificações de presença e propriedade da versão imprimível. O documento usa as fontes Liberation incorporadas pelo OpenPDF. Para nomes com caracteres fora da cobertura dessas fontes, a página orienta a usar a impressão do navegador para preservar a grafia.

O esquema é atualizado pelo Hibernate em uma instalação de aplicação única. A carga inicial e o registro de sessões foram projetados para a execução com uma instância do EventIF. Os nomes dos integrantes e o endereço do vídeo precisam ser preenchidos pela equipe.

## Solução de problemas

| Sintoma | Como resolver |
|---|---|
| Docker informa que não consegue conectar ao daemon | Inicie Docker Desktop ou o serviço Docker Engine, confirme `docker info` e repita a subida. |
| Porta 8080 em uso | Ajuste `APP_PORT` no `.env` do Compose. Para Maven, defina `SERVER_PORT` antes de iniciar. |
| Falha de autenticação no PostgreSQL | Confira o banco, o proprietário e a senha. O PostgreSQL aplica `POSTGRES_PASSWORD` na criação de um volume novo. Em um volume existente, altere a senha no próprio banco e ajuste a aplicação. |
| Maven acusa versão/release Java incompatível | Aponte `JAVA_HOME` para um JDK 21 e confira a JVM efetiva com `./mvnw -v` ou `.\mvnw.cmd -v`. |
| No Windows, o build limpo falha ao excluir `target/classes` | Pare a aplicação que usa essa pasta. Se o projeto estiver no OneDrive, confira o atributo de somente leitura de `target` e de seus subdiretórios ou compile uma cópia fora da pasta sincronizada. |
| Atividades de exemplo já começaram | As datas são preservadas no reinício. Crie um evento futuro com uma conta organizadora ou ajuste atividades que ainda aceitem edição. |
| Certificado indisponível | Confira a presença salva e o encerramento do evento. Use a mesma conta que realizou a inscrição. |
