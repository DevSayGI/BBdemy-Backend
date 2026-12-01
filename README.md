Guia de Configuração do Projeto (Quarkus + MongoDB)

Requisitos

Java JDK: versão 21 (o `pom.xml` compila com `release 21`)

Maven: 3.8+

Quarkus: 3.x

MongoDB: versão 6.x (local ou Atlas)

Node.js: 18+ (para frontend Angular)

Angular CLI: 16+

Compatível com Windows, macOS e Linux.

Etapas de Configuração

1. Instalar Dependências

Windows: baixar JDK Adoptium, instalar Maven via Apache Maven.

macOS/Linux: usar gerenciadores de pacotes (brew install openjdk@21 maven, apt install openjdk-21-jdk maven).

Instalar Node.js Node.js Downloads.

Instalar Angular CLI:

npm install -g @angular/cli

2. Configurar Banco de Dados MongoDB

Local: instalar via MongoDB Community.

Docker:

version: '3.8'
services:
  mongo:
    image: mongo:6
    ports:
      - "27017:27017"
    volumes:
      - mongo-data:/data/db
volumes:
  mongo-data:

Rodar:

docker-compose up -d

Atlas: criar cluster em MongoDB Atlas.

3. Configurar Backend Quarkus

Criar projeto Quarkus:

mvn io.quarkus:quarkus-maven-plugin:create \
    -DprojectGroupId=com.bbdemy \
    -DprojectArtifactId=backend \
    -DclassName="com.bbdemy.CursoResource" \
    -Dpath="/cursos"

Adicionar dependências no pom.xml:

<dependency>
  <groupId>io.quarkus</groupId>
  <artifactId>quarkus-mongodb-panache</artifactId>
</dependency>
<dependency>
  <groupId>io.quarkus</groupId>
  <artifactId>quarkus-resteasy</artifactId>
</dependency>

Configurar application.properties:

quarkus.mongodb.connection-string=mongodb://localhost:27017/bbdemy
quarkus.mongodb.database=bbdemy
quarkus.http.port=8080

Rodar em modo dev:

./mvnw quarkus:dev

4. Configurar Frontend Angular

Entrar na pasta frontend:

cd frontend
npm install
ng serve

Configurar, no frontend, src/core/api.config.ts:

mudar
export const USE_MOCK_API = true;
para 
export const USE_MOCK_API = false; 
para utilizar os dados do Banco de dados;

O banco de dados sendo utilizado é o Atlas Database, do MongoBD, para alterar ele entre em:
src/main/resources/application.properties
e altere a linha 24 para o seu link de conexão fornecido pelo Atlas.

Rodar em http://localhost:4200.

Boas Práticas de Versionamento

Usar Conventional Commits (feat:, fix:, chore:).

Criar branches por feature (feature/nome).

PRs revisados antes de merge.

Nunca versionar credenciais ou .env.

Adicionar .gitignore para backend e frontend.

Links Úteis

Quarkus Documentation
https://quarkus.io/guides/

MongoDB Documentation
https://www.mongodb.com/pt-br/docs/

Angular Documentation
https://angular.dev/

Node.js Documentation
https://nodejs.org/docs/latest/api/

## Testes

Com o MongoDB local rodando na porta 27017 (os testes usam o banco `bbdemy_test`):

./mvnw test

## Rotas da API

Todas as rotas respondem JSON. "Logado" significa qualquer perfil autenticado (ALUNO, PROFESSOR ou ADMIN), com o token JWT no cabeçalho `Authorization: Bearer <token>`.

**Autenticação e usuário**

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | `/auth/register` | público | Cadastro |
| POST | `/auth/login` | público | Login (devolve o token) |
| GET | `/auth/me`, `/auth/usuario/me` | logado | Dados do usuário logado |
| GET | `/usuario/me` | logado | Perfil do usuário logado |
| PUT | `/usuario/me` | logado | Atualiza nome, área, interesses e categorias favoritas |
| GET | `/usuario/me/pontos` | logado | Saldo de pontos e cursos criados |
| GET | `/usuario` | ADMIN | Lista todos os usuários |

**Cursos**

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| GET | `/cursos` | público | Catálogo de cursos publicados (com filtros) |
| GET | `/cursos/{id}` | logado | Detalhes do curso |
| POST | `/cursos` | PROFESSOR, ADMIN | Cria curso (`RASCUNHO` ou `EM_REVISAO`) |
| PUT | `/cursos/{id}` | PROFESSOR, ADMIN | Edita curso |
| POST | `/cursos/semelhantes` | PROFESSOR, ADMIN | Busca cursos parecidos (BE-18) |
| POST | `/cursos/{id}/visualizacoes` | público | Registra visualização |
| POST | `/cursos/{id}/avaliacoes` | logado | Avalia curso concluído (BE-20) |
| GET | `/cursos/{id}/avaliacoes/minha` | logado | Diz se o usuário já avaliou |
| POST | `/api/v1/courses/{id}/aulas` | PROFESSOR, ADMIN | Cria aula |
| POST | `/api/v1/courses/{id}/aulas/{aulaId}/contents` | PROFESSOR, ADMIN | Cria conteúdo da aula |
| GET | `/instrutores/me/cursos` | PROFESSOR, ADMIN | Cursos do instrutor logado |

**Curadoria e administração**

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| GET | `/cursos/pendentes` | ADMIN | Fila de cursos em revisão |
| GET | `/admin/cursos?status=` | ADMIN | Cursos por status |
| POST | `/cursos/{id}/aprovar` | ADMIN | Aprova curso |
| POST | `/cursos/{id}/rejeitar` | ADMIN | Rejeita curso |
| GET | `/cursos/{id}/semelhantes` | ADMIN | Cursos parecidos com o curso em revisão (BE-19) |
| GET | `/admin/resumo` | ADMIN | Totais de cursos e usuários |
| PUT | `/admin/usuarios/{id}/perfil` | ADMIN | Altera o perfil de acesso de um usuário |

**Aprendizado do aluno**

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | `/cursos/{id}/inscricoes` | logado | Inscrição no curso (BE-11) |
| GET | `/alunos/me/cursos` | logado | Histórico de cursos (BE-13) |
| GET | `/alunos/me/cursos/{id}/progresso` | logado | Progresso no curso (BE-12) |
| PUT | `/alunos/me/cursos/{id}/progresso` | logado | Registra aula acessada/concluída (BE-12) |
| GET | `/alunos/me/recomendacoes` | logado | Recomendações (BE-15/16) |
| POST | `/alunos/me/recomendacoes/{id}/feedback` | logado | Feedback de uma recomendação (BE-17) |
| GET | `/recomendacoes/perfil` | logado | Perfil e histórico usados na recomendação (BE-14) |

**Fórum** (`/cursos/{id}/forum/topicos`, todas para usuário logado com acesso ao curso)

| Método | Rota | Descrição |
|---|---|---|
| GET / POST | `/cursos/{id}/forum/topicos` | Lista / cria tópicos |
| PUT / DELETE | `/cursos/{id}/forum/topicos/{topicId}` | Edita / exclui tópico |
| PATCH | `/cursos/{id}/forum/topicos/{topicId}/resolvido` | Marca ou desmarca como resolvido |
| POST | `/cursos/{id}/forum/topicos/{topicId}/respostas` | Responde |
| PUT / DELETE | `/cursos/{id}/forum/topicos/{topicId}/respostas/{respostaId}` | Edita / exclui resposta |
| PATCH | `/cursos/{id}/forum/topicos/{topicId}/respostas/{respostaId}/oficial` | Marca resposta oficial |

## Respostas de erro (BE-21)

Todo erro da API segue o mesmo formato:

```json
{ "status": 404, "error": "Curso não encontrado." }
```

- `status` repete o código HTTP; `error` é a mensagem em português para mostrar ao usuário.
- Códigos usados: `400` (dados inválidos ou JSON malformado), `401` (sem login ou token inválido), `403` (perfil sem permissão), `404` (não encontrado ou rota inexistente), `409` (conflito, como e-mail já cadastrado ou avaliação repetida) e `500` (erro inesperado; os detalhes vão só para o log do servidor).
- O tratamento fica em `exception/GlobalExceptionHandler` e o formato em `dto/ErroResponse`. Nos serviços, basta lançar `BadRequestException`, `NotFoundException`, `ForbiddenException` ou `ClientErrorException` com a mensagem.
- O `401` é respondido pelo mecanismo de autenticação e vem sem corpo.

## Recomendação de cursos com IA (BE-15)

`GET /alunos/me/recomendacoes` (rota do front) devolve até `limite` cursos (padrão 5, máximo 20) no formato `[{ id, titulo, categoria, motivo, origem }]`.

**Modelo de IA:** `all-MiniLM-L6-v2`, pelo LangChain4j (`langchain4j-embeddings-all-minilm-l6-v2-q`). Ele roda dentro do próprio backend: é gratuito, não precisa de chave de API nem de internet, e é carregado no primeiro uso. A identificação de cursos semelhantes (BE-18) usa comparação lexical em Java e não depende deste modelo.

Como a recomendação é feita:

1. Os cursos em que o usuário se inscreveu viram um vetor (média dos embeddings de título, categoria, descrição e aulas).
2. Cada curso candidato é comparado com esse vetor (similaridade de cosseno), e os mais parecidos vêm primeiro.
3. No máximo 3 cursos da mesma categoria, quando há opções de outras categorias (diversidade, seção 2.4.1).
4. Cada item traz um `motivo` (explicabilidade, seção 2.4.4), por exemplo "Porque você está aprendendo sobre Programação.".

Regras: só cursos `PUBLICADO`; nunca cursos em que o usuário já está inscrito (inclui os concluídos) nem os que ele criou.

**Fallback** (`ai/RecomendacaoFallbackService`, seções 2.4.3 e 2.4.5): sem histórico, com a IA desligada (`bbdemy.ia.habilitada=false`) ou se o modelo falhar, a rota continua respondendo com os cursos mais procurados e, no empate, os mais recentes. Nesse caso `origem` vem `FALLBACK`; com IA, `IA`. O BE-16 completa o fallback com a área e os interesses do funcionário.

## Perfil para recomendação (BE-14)

- `PUT /usuario/me` aceita, além do `nome` (obrigatório), os campos opcionais `area`, `interesses` e `categoriasFavoritas`. Campo que não vem no JSON não é alterado; lista vazia limpa o campo. Espaços extras, itens vazios e repetidos são removidos.
- `GET /usuario/me` devolve esses três campos (listas vazias para usuários antigos).
- `GET /recomendacoes/perfil` (usuário logado) devolve `{ usuarioId, area, interesses, categorias, cursosConcluidos, cursosEmAndamento }`, juntando o perfil com o histórico de progresso. É a base de dados para o fallback por perfil do BE-16.

## Identificação de cursos semelhantes (BE-18)

- `POST /cursos/semelhantes` (PROFESSOR ou ADMIN) recebe JSON com `cursoId` opcional e `titulo`, `descricao` e `categoria`; campos de texto nulos ou vazios são aceitos e, se todos estiverem vazios, retorna `[]`. Devolve até cinco candidatos em `PUBLICADO` ou `EM_REVISAO` (incluindo os status legados equivalentes), em ordem decrescente de similaridade, excluindo `cursoId` quando informado.
- `GET /cursos/{courseId}/semelhantes` (ADMIN) compara o curso selecionado na curadoria, sem incluir o próprio curso. Um `courseId` inválido retorna `400`; um ID válido sem curso correspondente retorna `404`.
- Cada item devolvido contém `id`, `titulo`, `categoria`, `status` canônico, `autorId`, `similaridade` (0 a 1, arredondada para duas casas) e `criteriosEmComum` (lista com `TITULO`, `DESCRICAO` e/ou `ASSUNTO`). A comparação usa tokens normalizados sem acentos, pontuação ou stopwords básicas em português; o score é `0,50 × Jaccard(título) + 0,35 × Jaccard(descrição) + 0,15 × Jaccard(categoria)`. O limiar mínimo `0,30` é aplicado ao score bruto, antes do arredondamento.
- `POST /cursos` (201) e `PUT /cursos/{id}` (200) incluem `cursosSemelhantes` na resposta detalhada `CursoDetalheResponse`. Falhas ao consultar similaridade são registradas e retornam essa lista vazia, sem desfazer nem bloquear o salvamento. `GET /cursos/{id}` mantém o campo como lista vazia na resposta de detalhes.

## Similaridade na curadoria (BE-19)

- As filas administrativas `GET /admin/cursos?status=EM_REVISAO` (incluindo o alias legado `PENDENTE`) e `GET /cursos/pendentes` incluem `cursosSemelhantes` em cada curso pendente. A lista usa a comparação BE-18 e exclui o próprio curso.
- `GET /cursos/{id}` também inclui semelhantes quando o curso está em revisão e é consultado por ADMIN ou pelo professor autor. Para cursos publicados, inclusive no catálogo público `GET /cursos`, o campo permanece `[]`.
- A rota dedicada `GET /cursos/{courseId}/semelhantes` continua restrita a ADMIN. A similaridade é apenas informação para apoiar a decisão: aprovar e rejeitar mantêm seu fluxo atual, sem bloqueio automático. Se a busca falhar nas listagens ou nos detalhes, o backend registra aviso e retorna `cursosSemelhantes: []`.

## Pontos, avaliações e visualizações (BE-20)

- `POST /cursos/{courseId}/visualizacoes` é público, incrementa `visualizacoes` e devolve `{ cursoId, visualizacoes }`. Visualizações não concedem pontos.
- Após matrícula e conclusão do curso, um usuário autenticado pode enviar `POST /cursos/{courseId}/avaliacoes` com `{ "nota": 1..5, "comentario": "opcional" }`. Cada aluno avalia o curso uma vez; uma repetição retorna `409`. A resposta `201` inclui a avaliação, `pontosGerados`, `avaliacaoMedia` e `pontuacaoTotal`.
- Os pontos do criador são `10 × nota` por avaliação, sem teto; o valor é somado ao saldo em `Usuario.pontos` e ao total do curso em `Curso.pontuacaoTotal`. A média do curso é recalculada com duas casas decimais.
- `GET /usuario/me/pontos` retorna `{ usuarioId, nome, pontos, cursosCriados }`; cada resumo inclui `cursoId`, `titulo`, `visualizacoes`, `avaliacaoMedia` e `pontuacaoTotal`. Os endpoints de perfil existentes continuam expondo `pontos`.
- `CursoDetalheResponse` e `CursoDoProfessorResponse` também expõem `visualizacoes` e `pontuacaoTotal`; valores ausentes em documentos antigos são tratados como zero.

## Fórum do curso (BE-10A)

O fórum exige autenticação. O curso deve estar aprovado; alunos precisam ter um documento de inscrição na coleção `inscricao` com `usuarioId` e `cursoId` iguais aos IDs MongoDB (ObjectId em texto). Professores só acessam cursos cujo `autorId` corresponde ao próprio usuário; administradores podem acessar qualquer curso aprovado. A inscrição é criada pelo endpoint `POST /cursos/{courseId}/inscricoes` (BE-11, abaixo).

- `GET /cursos/{courseId}/forum/topicos` lista discussões pela atividade mais recente.
- `POST /cursos/{courseId}/forum/topicos` cria uma discussão.
- `POST /cursos/{courseId}/forum/topicos/{topicId}/respostas` adiciona uma resposta e devolve a discussão atualizada.
- `PUT /cursos/{courseId}/forum/topicos/{topicId}` edita título e texto; somente o autor do tópico ou ADMIN.
- `PUT /cursos/{courseId}/forum/topicos/{topicId}/respostas/{respostaId}` edita uma resposta; somente o autor da resposta ou ADMIN.
- `DELETE /cursos/{courseId}/forum/topicos/{topicId}` exclui a discussão e suas respostas; permitido ao autor do tópico, ao professor autor do curso ou ADMIN. Retorna `204`.
- `DELETE /cursos/{courseId}/forum/topicos/{topicId}/respostas/{respostaId}` exclui uma resposta; permitido ao autor da resposta, ao professor autor do curso ou ADMIN.
- `PATCH /cursos/{courseId}/forum/topicos/{topicId}/resolvido` alterna entre resolvido e reaberto; permitido ao autor do tópico, ao professor autor do curso ou ADMIN.
- `PATCH /cursos/{courseId}/forum/topicos/{topicId}/respostas/{respostaId}/oficial` alterna a marca oficial; somente o professor autor do curso ou ADMIN. Marcar uma resposta oficial desmarca as demais e resolve o tópico.

As novas rotas exigem autenticação (`ALUNO`, `PROFESSOR` ou `ADMIN`) e o mesmo acesso ao curso do fórum. Atualizações e exclusão de resposta retornam a discussão no contrato existente (`ForumTopicoResponse` com respostas `ForumRespostaResponse`); a exclusão do tópico retorna `204 No Content`.

Exemplo de criação de discussão:

```json
{
  "titulo": "Dúvida sobre a aula",
  "texto": "Como configurar o ambiente para acompanhar a aula?"
}
```

Exemplo de resposta:

```json
{
  "texto": "Consulte o material complementar da aula."
}
```

As respostas seguem os nomes do contrato Angular (`autorNome`, `autorPerfil`, `em`, `respostas`). As datas são persistidas como `criadoEm` e expostas como `em`; IDs de autores são derivados da identidade autenticada, nunca do corpo enviado pelo cliente.

## Cursos, painel do instrutor e curadoria (BE-10)

As rotas retornam arrays JSON, não objetos paginados. No catálogo, `GET /cursos` lista somente cursos `PUBLICADO`; os parâmetros opcionais `page` e `size` continuam disponíveis para paginação. A resposta contém `id`, `titulo`, `descricao`, `aulas`, `categoria`, `avaliacaoMedia` e `status`.

O painel do professor usa `GET /instrutores/me/cursos`, restrito a `PROFESSOR` ou `ADMIN`. O backend identifica o usuário pelo principal do JWT e retorna apenas cursos cujo `autorId` corresponde ao usuário autenticado, com `id`, `titulo`, `status`, `alunosInscritos` e `avaliacaoMedia`.

A fila de curadoria usa `GET /admin/cursos?status=EM_REVISAO` (somente `ADMIN`) e retorna `id`, `titulo`, `instrutor`, `matriculaInstrutor`, `unidade` e `dataSubmissao`. A aprovação e rejeição são `POST /cursos/{courseId}/aprovar` e `POST /cursos/{courseId}/rejeitar`; a rejeição recebe `{"motivo":"..."}`. A resposta contém os dados do curso e seu novo status.

Os status canônicos são `RASCUNHO`, `EM_REVISAO`, `PUBLICADO` e `REJEITADO`. Para documentos antigos, `DRAFT` e `ARCHIVED` são lidos como `RASCUNHO`; `PENDENTE` como `EM_REVISAO`; `PUBLISHED` e `APROVADO` como `PUBLICADO`. As respostas da API sempre serializam o status canônico. Cursos novos podem ser salvos pelo instrutor como `RASCUNHO` ou `EM_REVISAO`; a publicação e rejeição são feitas pela curadoria.

`GET /cursos/{id}` mantém os detalhes publicados visíveis para usuários autenticados. Para cursos ainda não publicados, somente `ADMIN` ou o `PROFESSOR` identificado como autor pode consultar detalhes.

## Inscrição e acesso aos conteúdos (BE-11)

As rotas seguem o contrato que o front já usa (`src/app/features/aprendizado/LEIAME.md` no repositório do front). Ambas exigem autenticação (`ALUNO`, `PROFESSOR` ou `ADMIN`).

- `POST /cursos/{courseId}/inscricoes` inscreve o usuário autenticado num curso publicado. Retorna `201` na primeira vez e `200` (com a mesma inscrição) se o usuário já estava inscrito, porque a sala de aula do front chama de novo quando o curso ainda não vem com `iniciado: true`. Curso inexistente ou não publicado retorna `404`.
- `GET /cursos/{courseId}` (detalhes do curso) traz, para o usuário autenticado:
  - `iniciado`: `true` se ele já se inscreveu no curso;
  - `materiais`: `[{ id, nome, tipo, url, aulaId }]`, os materiais cadastrados no curso.

O `url` dos materiais só é preenchido para quem pode acessar os conteúdos (a mesma regra do fórum); para os demais vem `null`, e a página de detalhes mostra só o nome do material.

| Quem | Recebe o link dos materiais |
|---|---|
| `ADMIN` | sempre |
| `PROFESSOR` autor do curso | sempre |
| Demais usuários | só depois de se inscrever |

Exemplo de `materiais` em `GET /cursos/{courseId}`:

```json
"iniciado": true,
"materiais": [
  { "id": "m1", "nome": "Apostila", "tipo": "PDF", "url": "https://.../apostila.pdf", "aulaId": "665f..." }
]
```

## Controle de progresso (BE-12)

Rotas do contrato do front (`aprendizado.service.ts`). O usuário vem do token; só quem está inscrito no curso tem progresso (sem inscrição → `403`).

- `GET /alunos/me/cursos/{courseId}/progresso` devolve o progresso do usuário no curso.
- `PUT /alunos/me/cursos/{courseId}/progresso` com `{ "aulaId": "...", "concluida": true }` registra a aula e devolve o progresso atualizado.
  - `concluida: false` só registra que o aluno abriu a aula (atualiza `ultimaAulaId`); não desfaz uma conclusão.
  - Concluir a mesma aula de novo não duplica.
  - Aula que não é do curso ou sem `aulaId` → `400`. Curso que não está publicado → `404` (o progresso já feito continua consultável pelo `GET`).

O progresso é contado por aula: `percentual` = aulas concluídas ÷ total de aulas do curso, arredondado. Ele é recalculado com as aulas atuais do curso, então aulas removidas deixam de contar. A inscrição (`POST /cursos/{id}/inscricoes`) já cria o progresso em 0%.

Estados (`status`), conforme a história 2.2.5: `NAO_INICIADO` (nenhuma aula aberta), `EM_ANDAMENTO` e `CONCLUIDO` (todas as aulas concluídas; registra `concluidoEm`).

Exemplo de resposta:

```json
{
  "cursoId": "665f...",
  "percentual": 33,
  "aulasConcluidas": ["665f...a1"],
  "totalAulas": 3,
  "aulasRestantes": 2,
  "moduloAtual": null,
  "proximaAulaId": "665f...a2",
  "proximaAulaTitulo": "Aula 2",
  "ultimaAulaId": "665f...a1",
  "atualizadoEm": "2026-11-20T18:00:00Z",
  "status": "EM_ANDAMENTO",
  "concluidoEm": null
}
```

As aulas ainda não têm módulo, então `moduloAtual` vem `null` e o front mostra "Conteúdo do curso".

## Histórico de cursos (BE-13)

`GET /alunos/me/cursos` (rota do front) lista os cursos em que o usuário autenticado se inscreveu, com o progresso de cada um, do último acesso para o mais antigo. Inclui cursos não iniciados, em andamento e concluídos (caso de teste CT10).

- Cada item tem `{ id, titulo, categoria, progresso }`, onde `progresso` é o mesmo objeto do `GET /alunos/me/cursos/{id}/progresso` (BE-12).
- Um curso que saiu de publicado continua no histórico; um curso apagado sai.
- Sem inscrições, a resposta é `[]`.

```json
[
  {
    "id": "665f...",
    "titulo": "Introdução a Java",
    "categoria": "Tecnologia",
    "progresso": { "cursoId": "665f...", "percentual": 50, "status": "EM_ANDAMENTO", "...": "..." }
  }
]
```

Com este guia, o time pode preparar o ambiente de desenvolvimento em Windows, macOS ou Linux e iniciar o trabalho no repositório com segurança e boas práticas.
