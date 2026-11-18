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

O fórum exige autenticação. O curso deve estar aprovado; alunos precisam ter um documento de inscrição na coleção `inscricao` com `usuarioId` e `cursoId` iguais aos IDs MongoDB (ObjectId em texto). Professores só acessam cursos cujo `autorId` corresponde ao próprio usuário; administradores podem acessar qualquer curso aprovado. A inscrição é criada pelo endpoint `POST /api/v1/courses/{courseId}/enroll` (BE-11, abaixo).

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

## Inscrição e acesso aos conteúdos (BE-11)

Ambos os endpoints exigem autenticação (`ALUNO`, `PROFESSOR` ou `ADMIN`).

- `POST /api/v1/courses/{courseId}/enroll` inscreve o usuário autenticado num curso aprovado. Retorna `201` na primeira vez e `200` (com a mesma inscrição) se o usuário já estava inscrito; curso inexistente ou não aprovado retorna `404`.
- `GET /api/v1/courses/{courseId}/contents` retorna as aulas e os materiais do curso, ordenados por `ordem`, incluindo o `urlMaterial` de cada conteúdo (o `embedding` não é exposto).

Regra de acesso aos conteúdos (a mesma do fórum):

| Quem | Acesso |
|---|---|
| `ADMIN` | qualquer curso, inclusive em revisão (para a curadoria) |
| `PROFESSOR` autor do curso | o próprio curso, inclusive em revisão |
| Demais usuários | somente curso aprovado e com inscrição; sem inscrição → `403` |

Exemplo de resposta de `GET /api/v1/courses/{courseId}/contents`:

```json
{
  "cursoId": "665f...",
  "titulo": "Introdução a Java",
  "totalAulas": 1,
  "totalConteudos": 2,
  "aulas": [
    {
      "id": "665f...",
      "titulo": "Aula 1",
      "ordem": 1,
      "conteudos": [
        { "id": "665f...", "titulo": "Vídeo", "tipo": "VIDEO", "ordem": 1, "urlMaterial": "https://...", "duracaoSegundos": 600, "resumo": null },
        { "id": "665f...", "titulo": "Apostila", "tipo": "TEXTO", "ordem": 2, "urlMaterial": "https://...", "duracaoSegundos": 0, "resumo": null }
      ]
    }
  ]
}
```

Com este guia, o time pode preparar o ambiente de desenvolvimento em Windows, macOS ou Linux e iniciar o trabalho no repositório com segurança e boas práticas.
