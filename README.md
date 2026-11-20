Guia de Configuração do Projeto (Quarkus + MongoDB)

Requisitos

Java JDK: versão 17 ou superior

Maven: 3.8+

Quarkus: 3.x

MongoDB: versão 6.x (local ou Atlas)

Node.js: 18+ (para frontend Angular)

Angular CLI: 16+

Compatível com Windows, macOS e Linux.

Etapas de Configuração

1. Instalar Dependências

Windows: baixar JDK Adoptium, instalar Maven via Apache Maven.

macOS/Linux: usar gerenciadores de pacotes (brew install openjdk maven, apt install openjdk-17-jdk maven).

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

## Fórum do curso (BE-10A)

O fórum exige autenticação. O curso deve estar aprovado; alunos precisam ter um documento de inscrição na coleção `inscricao` com `usuarioId` e `cursoId` iguais aos IDs MongoDB (ObjectId em texto). Professores só acessam cursos cujo `autorId` corresponde ao próprio usuário; administradores podem acessar qualquer curso aprovado. A inscrição é criada pelo endpoint `POST /cursos/{courseId}/inscricoes` (BE-11, abaixo).

- `GET /cursos/{courseId}/forum/topicos` lista discussões pela atividade mais recente.
- `POST /cursos/{courseId}/forum/topicos` cria uma discussão.
- `POST /cursos/{courseId}/forum/topicos/{topicId}/respostas` adiciona uma resposta e devolve a discussão atualizada.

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

Os status canônicos são `RASCUNHO`, `EM_REVISAO`, `PUBLICADO` e `REJEITADO`. Para documentos antigos, `DRAFT` e `PENDENTE` são lidos como `EM_REVISAO`; `PUBLISHED` e `APROVADO` como `PUBLICADO`; `ARCHIVED` como `RASCUNHO`. As respostas da API sempre serializam o status canônico. Cursos novos podem ser salvos pelo instrutor como `RASCUNHO` ou `EM_REVISAO`; a publicação e rejeição são feitas pela curadoria.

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
